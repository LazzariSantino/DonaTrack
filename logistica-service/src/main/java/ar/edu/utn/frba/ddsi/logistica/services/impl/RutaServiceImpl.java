package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.UbicacionDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.FotoEntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.*;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.DetalleEntregaPlanificada;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ubicacion;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.SolicitudPlanificacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class RutaServiceImpl implements RutaService {

    private static final Logger log = LoggerFactory.getLogger(RutaServiceImpl.class);

    private final RutaRepository rutaRepository;
    private final CamionRepository camionRepository;
    private final EntregaRepository entregaRepository;
    private final SolicitudPlanificacionRepository solicitudPlanificacionRepository;
    private final LogisticaEventPublisher logisticaEventPublisher;

    public RutaServiceImpl(RutaRepository rutaRepository, CamionRepository camionRepository,
                            EntregaRepository entregaRepository, SolicitudPlanificacionRepository solicitudPlanificacionRepository,
                            LogisticaEventPublisher logisticaEventPublisher) {
        this.rutaRepository = rutaRepository;
        this.camionRepository = camionRepository;
        this.entregaRepository = entregaRepository;
        this.solicitudPlanificacionRepository = solicitudPlanificacionRepository;
        this.logisticaEventPublisher = logisticaEventPublisher;
    }

    @Override
    public List<RutaResponse> getAll() {
        return rutaRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public RutaResponse findById(String id) {
        return toResponse(getRutaOrThrow(id));
    }

    // El webhook y la consulta del estado pueden traer el mismo resultado casi a la vez. Con
    // el candado, el segundo encuentra la solicitud ya cerrada y no crea las rutas de nuevo.
    @Async
    @Override
    public synchronized void recibirPlanificacion(RutaPlanificacionCallbackRequest request) {
        log.info("Procesando el resultado de una planificación en segundo plano...");

        if (request == null || request.requestId() == null) {
            log.error("El resultado de la planificación llegó vacío o sin requestId, se ignora");
            return;
        }

        SolicitudPlanificacion solicitud = solicitudPlanificacionRepository.findByRequestId(request.requestId())
                .orElse(null);
        if (solicitud == null) {
            log.error("No se encontró la solicitud de planificación pendiente para requestId={}, se ignora el resultado",
                    request.requestId());
            return;
        }
        if (!solicitud.estaPendiente()) {
            log.warn("La solicitud requestId={} ya está {}, se ignora el resultado repetido",
                    request.requestId(), solicitud.getEstado());
            return;
        }

        if (!request.fueExitoso()) {
            RutaPlanificacionErrorDTO error = request.error();
            String motivo = error != null ? error.code() + ": " + error.message() : "sin detalle";
            log.error("La planificación de rutas falló. requestId={} motivo={}", request.requestId(), motivo);
            solicitud.marcarFallida(motivo);
            solicitudPlanificacionRepository.save(solicitud);
            return;
        }

        try {
            long rutasCreadas = request.rutas().stream()
                    .map(rutaDTO -> crearRutaDesdePlanificacion(rutaDTO, solicitud))
                    .filter(Objects::nonNull)
                    .count();

            List<String> codigosSinAsignar = request.entregasNoAsignadas().stream()
                    .map(EntregaNoAsignadaDTO::deliveryCode)
                    .toList();
            if (!codigosSinAsignar.isEmpty()) {
                log.warn("La planificación devolvió {} entregas sin asignar, quedan en Asignación Realizada para el próximo lote: {}",
                        codigosSinAsignar.size(), codigosSinAsignar);
            }

            solicitud.marcarCompletada(codigosSinAsignar);
            solicitudPlanificacionRepository.save(solicitud);
            log.info("Planificación guardada. requestId={} rutasCreadas={}", request.requestId(), rutasCreadas);
        } catch (RuntimeException e) {
            log.error("Error procesando la planificación requestId={}, se marca la solicitud como fallida",
                    request.requestId(), e);
            solicitud.marcarFallida("Error al procesar el callback: " + e.getMessage());
            solicitudPlanificacionRepository.save(solicitud);
        }
    }

    @Override
    public synchronized void descartar(String id) {
        Ruta ruta = getRutaOrThrow(id);
        if (!ruta.estaPlanificada()) {
            throw new ConflictException("Solo se puede descartar una ruta planificada, y está " + ruta.getEstado());
        }
        for (Entrega entrega : cargarEntregas(ruta.entregasPendientesIds())) {
            if (entrega.estaPendiente()) {
                entrega.cancelar();
                logisticaEventPublisher.encolarEntregaCancelada(entrega);
                entregaRepository.save(entrega);
            }
        }
        rutaRepository.delete(ruta);
        log.info("Ruta {} descartada: sus donaciones vuelven al próximo lote de planificación", id);
    }

    @Override
    public RutaResponse iniciarRuta(String id) {
        Ruta ruta = getRutaOrThrow(id);
        ruta.iniciarRecorrido();

        List<Entrega> entregas = cargarEntregas(ruta.entregasPendientesIds());
        entregas.forEach(Entrega::iniciarTraslado);

        entregas.forEach(entregaRepository::save);
        logisticaEventPublisher.encolarRutaIniciada(ruta, entregas);
        Ruta rutaGuardada = rutaRepository.save(ruta);

        return toResponse(rutaGuardada);
    }

    private Ruta crearRutaDesdePlanificacion(RutaPlanificadaDTO rutaDTO, SolicitudPlanificacion solicitud) {
        ObjectId camionId = parsearCamionId(rutaDTO.truckId());
        if (camionId == null) {
            log.error("La ruta planificada trae un truckId inválido: '{}', se descarta", rutaDTO.truckId());
            return null;
        }
        Camion camion = camionRepository.findById(camionId).orElse(null);
        if (camion == null) {
            log.error("No se encontró camión con id {}, se descarta la ruta planificada", camionId);
            return null;
        }
        if (rutaDTO.stops() == null || rutaDTO.stops().isEmpty()) {
            log.warn("La ruta planificada para el camión {} no tiene paradas, se descarta", camionId);
            return null;
        }

        LocalDate fecha = solicitud.getFechaPlanificada() != null
                ? solicitud.getFechaPlanificada()
                : LocalDate.now().plusDays(1);
        Ruta ruta = new Ruta(camion.getIdCamion(), fecha);

        List<StopPlanificadoDTO> paradasOrdenadas = rutaDTO.stops().stream()
                .sorted(Comparator.comparing(StopPlanificadoDTO::stopNumber))
                .toList();

        for (StopPlanificadoDTO parada : paradasOrdenadas) {
            DetalleEntregaPlanificada detalle = solicitud.buscarDetalle(parada.deliveryCode()).orElse(null);
            if (detalle == null) {
                log.error("No se encontró el detalle de la parada deliveryCode={}, se omite del recorrido del camión {}",
                        parada.deliveryCode(), camionId);
                continue;
            }

            Entrega entrega = new Entrega(detalle.getEntidadBeneficiariaId(), camion.getIdCamion());
            detalle.getDonacionIds().forEach(entrega::agregarDonacionId);
            if (entrega.getDonacionIds().isEmpty()) {
                log.warn("La parada {} quedó sin donaciones válidas, se omite del recorrido del camión {}",
                        parada.deliveryCode(), camionId);
                continue;
            }

            entrega.setId(new ObjectId());
            logisticaEventPublisher.encolarEntregaPlanificada(entrega);
            entregaRepository.save(entrega);
            ruta.agregarDestino(new Destino(detalle.getDireccion(), entrega.getId()));
        }

        if (ruta.getDestinosPendientes().isEmpty()) {
            log.warn("La ruta del camión {} quedó sin destinos válidos, no se guarda", camionId);
            return null;
        }

        return rutaRepository.save(ruta);
    }

    private ObjectId parsearCamionId(String truckId) {
        try {
            return truckId != null ? new ObjectId(truckId) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public List<RutaResponse> historialDeCamion(String camionId) {
        ObjectId id;
        try {
            id = new ObjectId(camionId);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("No se encontró camión con id " + camionId);
        }
        return rutaRepository.findDeCamion(id).stream().map(this::toResponse).toList();
    }

    @Override
    public Optional<RutaResponse> activaDeCamion(String camionId) {
        return rutaRepository.findActivaDeCamion(new ObjectId(camionId)).map(this::toResponse);
    }

    private Ruta getRutaOrThrow(String id) {
        ObjectId objectId;
        try {
            objectId = new ObjectId(id);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("No se encontró ruta con id " + id);
        }
        return rutaRepository.findById(objectId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró ruta con id " + id));
    }

    private List<Entrega> cargarEntregas(List<ObjectId> ids) {
        return ids.stream()
                .map(entregaId -> entregaRepository.findById(entregaId)
                        .orElseThrow(() -> new IllegalStateException(
                                "La ruta referencia una entrega inexistente: " + entregaId)))
                .toList();
    }

    private RutaResponse toResponse(Ruta ruta) {
        return new RutaResponse(
                ruta.getId().toHexString(),
                ruta.getCamionId() != null ? ruta.getCamionId().toHexString() : null,
                ruta.getFecha(),
                ruta.getEstado().name(),
                ruta.getDestinosPendientes().stream().map(this::toDestinoResponse).toList(),
                ruta.getDestinosEntregados().stream().map(this::toDestinoResponse).toList(),
                ruta.getDestinosFallidos().stream().map(this::toDestinoResponse).toList()
        );
    }

    private DestinoResponse toDestinoResponse(Destino destino) {
        DireccionDTO direccionDTO = new DireccionDTO(
                destino.getDireccion().getCalle(),
                destino.getDireccion().getAltura(),
                destino.getDireccion().getPiso(),
                destino.getDireccion().getDepartamento(),
                destino.getDireccion().getLocalidad(),
                destino.getDireccion().getProvincia(),
                destino.getDireccion().getCodPostal(),
                destino.getDireccion().getLatitud(),
                destino.getDireccion().getLongitud()
        );
        Entrega entrega = entregaRepository.findById(destino.getEntregaId()).orElse(null);
        return new DestinoResponse(direccionDTO, entrega != null ? toEntregaResponse(entrega) : null);
    }

    private EntregaResponse toEntregaResponse(Entrega entrega) {
        Camion camion = entrega.getCamionId() != null
                ? camionRepository.findById(entrega.getCamionId()).orElse(null)
                : null;
        return new EntregaResponse(
                entrega.getId().toHexString(),
                entrega.getEntidadBeneficiariaId(),
                entrega.getCamionId() != null ? entrega.getCamionId().toHexString() : null,
                entrega.getEstado().name(),
                entrega.getMotivoFallo(),
                entrega.getDonacionIds(),
                camion != null && entrega.estaEnTraslado() ? toUbicacionDTO(camion.getUbicacionActual()) : null,
                entrega.getFotos().stream()
                        .map(foto -> new FotoEntregaResponse(foto.getUrl(), foto.getFechaSubida()))
                        .toList(),
                entrega.getTokenDeSeguimiento(),
                entrega.fechaDelEstadoActual()
        );
    }

    private UbicacionDTO toUbicacionDTO(Ubicacion ubicacion) {
        if (ubicacion == null) return null;
        return new UbicacionDTO(ubicacion.getLatitud(), ubicacion.getLongitud(), ubicacion.getVelocidad(), ubicacion.getTimestamp());
    }
}
