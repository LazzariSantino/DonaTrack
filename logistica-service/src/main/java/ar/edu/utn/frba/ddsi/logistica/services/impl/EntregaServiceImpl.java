package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.UbicacionDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.FotoEntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.FotoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ubicacion;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.services.EntregaService;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;

@Service
public class EntregaServiceImpl implements EntregaService {

    private static final Logger log = LoggerFactory.getLogger(EntregaServiceImpl.class);

    private final EntregaRepository entregaRepository;
    private final CamionRepository camionRepository;
    private final RutaRepository rutaRepository;
    private final LogisticaEventPublisher logisticaEventPublisher;

    public EntregaServiceImpl(EntregaRepository entregaRepository, CamionRepository camionRepository,
                               RutaRepository rutaRepository, LogisticaEventPublisher logisticaEventPublisher) {
        this.entregaRepository = entregaRepository;
        this.camionRepository = camionRepository;
        this.rutaRepository = rutaRepository;
        this.logisticaEventPublisher = logisticaEventPublisher;
    }

    @Override
    public List<EntregaResponse> getAll() {
        return entregaRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public List<EntregaResponse> getAll(String estado) {
        if (estado == null || estado.isBlank()) {
            return this.getAll();
        }
        EstadoEntrega buscado;
        try {
            buscado = EstadoEntrega.valueOf(estado.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("No existe el estado de entrega " + estado);
        }
        return entregaRepository.findAll().stream()
                .filter(entrega -> entrega.getEstado() == buscado)
                .map(this::toResponse)
                .toList();
    }

    @Override
    public EntregaResponse findById(String id) {
        return toResponse(getEntregaOrThrow(id));
    }

    @Override
    public EntregaResponse findByDonacionId(Long donacionId) {
        Entrega entrega = entregaRepository.findByDonacionId(donacionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró una entrega para la donación con id " + donacionId));
        return toResponse(entrega);
    }

    @Override
    public EntregaResponse findByTokenDeSeguimiento(String token) {
        return entregaRepository.findByTokenDeSeguimiento(token)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No hay una entrega con ese enlace de seguimiento"));
    }

    @Override
    public List<EntregaResponse> findByEntidadBeneficiariaId(Long entidadBeneficiariaId) {
        return entregaRepository.findByEntidadBeneficiariaId(entidadBeneficiariaId).stream()
                .map(this::toResponse)
                .toList();
    }

    // La entrega y el evento para donaciones-service se guardan en el mismo documento; el relay
    // lo publica después. Así el chofer registra la entrega aunque donaciones-service esté caído.

    @Override
    public EntregaResponse confirmarRecepcion(String id, List<String> urlsDeFotos) {
        Entrega entrega = getEntregaOrThrow(id);
        entrega.confirmarRecepcion(urlsDeFotos);
        Ruta ruta = rutaDeLaEntrega(entrega);
        ruta.marcarDestinoEntregado(entrega.getId());

        Camion camion = buscarCamion(entrega.getCamionId());
        logisticaEventPublisher.encolarEntregaExitosa(entrega, camion);
        Entrega entregaGuardada = entregaRepository.save(entrega);
        rutaRepository.save(ruta);

        return toResponse(entregaGuardada, camion);
    }

    @Override
    public EntregaResponse marcarComoNoRecibida(String id, String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new BusinessException("El motivo de la entrega no recibida es obligatorio");
        }
        Entrega entrega = getEntregaOrThrow(id);
        String motivoNormalizado = motivo.trim();
        entrega.marcarComoNoRecibida(motivoNormalizado);
        Ruta ruta = rutaDeLaEntrega(entrega);
        ruta.marcarDestinoFallido(entrega.getId());

        logisticaEventPublisher.encolarEntregaFallida(entrega);
        Entrega entregaGuardada = entregaRepository.save(entrega);
        rutaRepository.save(ruta);
        Camion camion = buscarCamion(entregaGuardada.getCamionId());

        return toResponse(entregaGuardada, camion);
    }

    @Override
    public EntregaResponse devolverADeposito(String id) {
        Entrega entrega = getEntregaOrThrow(id);
        entrega.devolverADeposito();

        logisticaEventPublisher.encolarEntregaDevuelta(entrega);
        return toResponse(entregaRepository.save(entrega));
    }

    // Es la otra salida de una entrega NO_RECIBIDA: en vez de volver al depósito, las donaciones
    // pasan a ASIGNACION_REALIZADA y el próximo lote las planifica de nuevo hacia la misma entidad.
    @Override
    public EntregaResponse reprogramar(String id) {
        Entrega entrega = getEntregaOrThrow(id);
        entrega.reprogramar();

        logisticaEventPublisher.encolarEntregaCancelada(entrega);
        return toResponse(entregaRepository.save(entrega));
    }

    private Ruta rutaDeLaEntrega(Entrega entrega) {
        return rutaRepository.findByEntregaPendiente(entrega.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "La entrega " + entrega.getId() + " no figura como destino pendiente de ninguna ruta"));
    }

    @Override
    public EntregaResponse agregarFoto(String id, String url) {
        Entrega entrega = getEntregaOrThrow(id);
        entrega.agregarFoto(url);

        return toResponse(entregaRepository.save(entrega));
    }

    private Entrega getEntregaOrThrow(String id) {
        ObjectId objectId;
        try {
            objectId = new ObjectId(id);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("No se encontró entrega con id " + id);
        }
        return entregaRepository.findById(objectId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró entrega con id " + id));
    }

    private Camion buscarCamion(ObjectId camionId) {
        return camionId != null ? camionRepository.findById(camionId).orElse(null) : null;
    }

    private EntregaResponse toResponse(Entrega entrega) {
        return toResponse(entrega, buscarCamion(entrega.getCamionId()));
    }

    private EntregaResponse toResponse(Entrega entrega, Camion camion) {
        return new EntregaResponse(
                entrega.getId().toHexString(),
                entrega.getEntidadBeneficiariaId(),
                entrega.getCamionId() != null ? entrega.getCamionId().toHexString() : null,
                entrega.getEstado().name(),
                entrega.getMotivoFallo(),
                entrega.getDonacionIds(),
                camion != null && entrega.estaEnTraslado() ? toUbicacionDTO(camion.getUbicacionActual()) : null,
                entrega.getFotos().stream().map(this::toFotoResponse).toList(),
                entrega.getTokenDeSeguimiento(),
                entrega.fechaDelEstadoActual()
        );
    }

    private UbicacionDTO toUbicacionDTO(Ubicacion ubicacion) {
        if (ubicacion == null) return null;
        return new UbicacionDTO(ubicacion.getLatitud(), ubicacion.getLongitud(), ubicacion.getVelocidad(), ubicacion.getTimestamp());
    }

    private FotoEntregaResponse toFotoResponse(FotoEntrega foto) {
        return new FotoEntregaResponse(foto.getUrl(), foto.getFechaSubida());
    }
}
