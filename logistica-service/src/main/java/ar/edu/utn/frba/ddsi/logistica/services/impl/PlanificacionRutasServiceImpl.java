package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.adapters.PlanificadorRutasExternoAdapter;
import ar.edu.utn.frba.ddsi.logistica.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.CallbackUrlRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.DonacionParaPlanificarDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.EstadoPlanificacionExternaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.PlanificacionExternaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionErrorDTO;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.IntegracionException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.DetalleEntregaPlanificada;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Direccion;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.SolicitudPlanificacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.PlanificacionRutasService;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PlanificacionRutasServiceImpl implements PlanificacionRutasService {

    private static final Logger log = LoggerFactory.getLogger(PlanificacionRutasServiceImpl.class);
    private static final ZoneId ZONA_OPERATIVA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final java.time.LocalTime INICIO_JORNADA = java.time.LocalTime.of(8, 0);
    private static final java.time.LocalTime FIN_JORNADA = java.time.LocalTime.of(18, 0);
    private java.time.Clock reloj = java.time.Clock.system(ZONA_OPERATIVA);
    private static final int TAMANO_PAGINA_DONACIONES = 100;

    // Los dos topes de una solicitud, que hay que respetar a la vez. La consigna cuenta
    // donaciones ("cada ejecución procesa como máximo 100 donaciones a entregar") y el
    // proveedor cuenta entregas y camiones (en su swagger, deliveries 1-100 y trucks 1-10).
    // Una entrega del proveedor es una parada, así que las donaciones que van a una misma
    // entidad viajan como una sola entrega y entregas <= donaciones: topear en 100 donaciones
    // cumple los dos límites.
    private static final int MAXIMO_DONACIONES_POR_LOTE = 100;
    private static final int MAXIMO_ENTREGAS_POR_LOTE = 100;
    private static final int MAXIMO_CAMIONES_POR_LOTE = 10;

    private static final double DEPOSITO_LATITUD = -34.5985;
    private static final double DEPOSITO_LONGITUD = -58.4201;
    private static final String DEPOSITO_DIRECCION = "Medrano 951, CABA";

    // Una solicitud que el proveedor no termina en este tiempo se da por perdida: si no, se
    // la consultaría para siempre y sus donaciones no volverían a planificarse.
    private static final Duration ESPERA_MAXIMA = Duration.ofMinutes(30);

    private final DonacionesClient donacionesClient;
    private final CamionRepository camionRepository;
    private final PlanificadorRutasExternoAdapter adapter;
    private final SolicitudPlanificacionRepository solicitudPlanificacionRepository;
    private final RutaService rutaService;
    private final int jornadasAPlanificar;
    private final int reintentosDeNoAsignadas;
    private final String callbackUrlConfigurada;

    public PlanificacionRutasServiceImpl(DonacionesClient donacionesClient, CamionRepository camionRepository,
                                          PlanificadorRutasExternoAdapter adapter,
                                          SolicitudPlanificacionRepository solicitudPlanificacionRepository,
                                          RutaService rutaService,
                                          @Value("${api.rutas.jornadas-a-planificar:3}") int jornadasAPlanificar,
                                          @Value("${api.rutas.reintentos-de-no-asignadas:1}") int reintentosDeNoAsignadas,
                                          @Value("${api.rutas.callback-url:}") String callbackUrlConfigurada) {
        this.donacionesClient = donacionesClient;
        this.camionRepository = camionRepository;
        this.adapter = adapter;
        this.solicitudPlanificacionRepository = solicitudPlanificacionRepository;
        this.rutaService = rutaService;
        this.jornadasAPlanificar = Math.max(jornadasAPlanificar, 1);
        this.reintentosDeNoAsignadas = Math.max(reintentosDeNoAsignadas, 0);
        this.callbackUrlConfigurada = callbackUrlConfigurada;
    }

    @Override
    public List<SolicitudPlanificacion> listarSolicitudes() {
        return solicitudPlanificacionRepository.findAll();
    }

    // Lo que trae la consulta termina en el mismo método que el webhook. Si llegaron los dos,
    // el segundo encuentra la solicitud cerrada y no hace nada.
    @Override
    public void consultarSolicitudesAbiertas() {
        // El mock contesta en el momento por el propio callback: no hay nada que consultar.
        if (adapter.esMock()) {
            return;
        }
        LocalDateTime vencidaSiEsAnteriorA = LocalDateTime.now().minus(ESPERA_MAXIMA);
        for (SolicitudPlanificacion solicitud : solicitudPlanificacionRepository.findPendientes()) {
            EstadoPlanificacionExternaResponse estado = this.estadoONada(solicitud.getRequestId());
            if (estado != null && estado.termino()) {
                rutaService.recibirPlanificacion(estado.comoCallback());
            } else if (solicitud.getFechaCreacion().isBefore(vencidaSiEsAnteriorA)) {
                rutaService.recibirPlanificacion(RutaPlanificacionCallbackRequest.fallido(
                        solicitud.getRequestId(), Instant.now().toString(),
                        new RutaPlanificacionErrorDTO("SIN_RESPUESTA", "El proveedor no terminó la planificación en "
                                + ESPERA_MAXIMA.toMinutes() + " minutos")));
            }
        }
    }

    // Un error al consultar no cierra la solicitud: se vuelve a intentar en la próxima vuelta
    // hasta que se venza.
    private EstadoPlanificacionExternaResponse estadoONada(String requestId) {
        try {
            return adapter.consultarEstado(requestId);
        } catch (RestClientException e) {
            log.warn("No se pudo consultar el estado de la planificación requestId={}: {}", requestId, e.getMessage());
            return null;
        }
    }

    @Override
    public RegistroGrupoResponse registrarGrupo(RegistroGrupoRequest registro) {
        String callbackUrl = registro != null && StringUtils.hasText(registro.callbackUrl())
                ? registro.callbackUrl()
                : callbackUrlConfigurada;
        if (registro == null || !StringUtils.hasText(registro.groupName()) || !StringUtils.hasText(callbackUrl)) {
            throw new BusinessException("Hacen falta groupName y callbackUrl (o la variable API_RUTAS_CALLBACK_URL)");
        }
        try {
            return adapter.registrarGrupo(new RegistroGrupoRequest(registro.groupName(), callbackUrl))
                    .conInstrucciones();
        } catch (RestClientException e) {
            throw new IntegracionException("El proveedor de rutas no registró el grupo: " + e.getMessage(), e);
        }
    }

    @Override
    public CallbackUrlRequest cambiarCallback(String callbackUrl) {
        String destino = StringUtils.hasText(callbackUrl) ? callbackUrl : callbackUrlConfigurada;
        if (!StringUtils.hasText(destino)) {
            throw new BusinessException("Hace falta la callbackUrl (o la variable API_RUTAS_CALLBACK_URL)");
        }
        try {
            return adapter.cambiarCallback(destino);
        } catch (RestClientException e) {
            throw new IntegracionException("El proveedor de rutas no cambió el callback: " + e.getMessage(), e);
        }
    }

    @Override
    public void planificarRutasDelDia() {
        this.planificar(false);
    }

    @Override
    public void planificarAhora() {
        this.planificar(true);
    }

    private void planificar(boolean aDemanda) {
        List<DonacionParaPlanificarDTO> donaciones;
        try {
            donaciones = obtenerTodasLasDonacionesPendientes();
        } catch (IntegracionException e) {
            log.error("No se pudo obtener el listado de donaciones pendientes, se aborta la planificación: {}", e.getMessage());
            return;
        }

        Set<Long> yaEnviadas = donacionesYaComprometidas();
        List<DonacionParaPlanificarDTO> aPlanificar = donaciones.stream()
                .filter(donacion -> !yaEnviadas.contains(donacion.donacionId()))
                .toList();
        if (donaciones.size() != aPlanificar.size()) {
            log.info("{} donaciones ya viajan en una solicitud sin respuesta del proveedor o esperan una "
                    + "replanificación, no se vuelven a pedir.", donaciones.size() - aPlanificar.size());
        }
        if (aPlanificar.isEmpty()) {
            log.info("No hay donaciones en Asignacion Realizada para planificar en este momento.");
            return;
        }

        List<Camion> camionesDisponibles = camionRepository.findAll().stream()
                .filter(camion -> rutaService.activaDeCamion(camion.getIdCamion().toHexString()).isEmpty())
                .toList();
        if (camionesDisponibles.isEmpty()) {
            log.warn("No hay camiones sin una ruta planificada o en curso, se aborta la solicitud de planificacion.");
            return;
        }

        enviarLotes(armarLotes(paradasDe(aPlanificar)), camionesDisponibles, 0, aDemanda);
    }

    // La consigna pide que las entregas que el planificador no pudo asignar las volvamos a
    // planificar nosotros: se mandan en una solicitud nueva, para la primera jornada que
    // todavía no tiene camiones comprometidos.
    @Override
    public void replanificarNoAsignadas() {
        for (SolicitudPlanificacion solicitud : solicitudPlanificacionRepository.findEsperandoReplanificacion()) {
            List<DetalleEntregaPlanificada> noAsignadas = solicitud.detallesNoAsignados();
            solicitud.marcarNoAsignadasReplanificadas();
            solicitudPlanificacionRepository.save(solicitud);

            if (noAsignadas.isEmpty()) {
                continue;
            }
            if (solicitud.getIntento() >= reintentosDeNoAsignadas) {
                log.warn("Las {} entregas sin asignar de requestId={} ya se replanificaron {} vez/veces: quedan en "
                                + "Asignación Realizada para la próxima corrida.",
                        noAsignadas.size(), solicitud.getRequestId(), solicitud.getIntento());
                continue;
            }

            List<Camion> camiones = camionRepository.findAll();
            if (camiones.isEmpty()) {
                log.warn("No hay camiones registrados, las entregas sin asignar de requestId={} esperan.",
                        solicitud.getRequestId());
                continue;
            }

            log.info("Replanificando {} entregas que el proveedor no asignó en la solicitud requestId={}.",
                    noAsignadas.size(), solicitud.getRequestId());
            enviarLotes(armarLotes(noAsignadas), camiones, solicitud.getIntento() + 1, false);
        }
    }

    private List<DonacionParaPlanificarDTO> obtenerTodasLasDonacionesPendientes() {
        List<DonacionParaPlanificarDTO> todas = new ArrayList<>();
        int pagina = 0;
        while (true) {
            Pageable pageable = PageRequest.of(pagina, TAMANO_PAGINA_DONACIONES);
            List<DonacionParaPlanificarDTO> donaciones = donacionesClient.obtenerDonacionesParaPlanificacion(pageable);
            todas.addAll(donaciones);
            if (donaciones.size() < TAMANO_PAGINA_DONACIONES) {
                return todas;
            }
            pagina++;
        }
    }

    // Donaciones que no hay que volver a pedir: las de una solicitud que el proveedor todavía
    // no respondió y las que esperan la replanificación de una entrega sin asignar.
    private Set<Long> donacionesYaComprometidas() {
        Set<Long> ids = solicitudPlanificacionRepository.findPendientes().stream()
                .flatMap(solicitud -> solicitud.donacionIds().stream())
                .collect(Collectors.toSet());
        solicitudPlanificacionRepository.findEsperandoReplanificacion()
                .forEach(solicitud -> ids.addAll(solicitud.donacionIdsNoAsignados()));
        return ids;
    }

    // Una parada por entidad beneficiaria: es una sola dirección, así que para el proveedor es
    // una sola entrega. Una entidad con más de 100 donaciones es la única que se parte.
    private List<DetalleEntregaPlanificada> paradasDe(List<DonacionParaPlanificarDTO> donaciones) {
        Map<Long, List<DonacionParaPlanificarDTO>> porEntidad = donaciones.stream()
                .collect(Collectors.groupingBy(DonacionParaPlanificarDTO::entidadBeneficiariaId,
                        LinkedHashMap::new, Collectors.toList()));

        List<DetalleEntregaPlanificada> paradas = new ArrayList<>();
        porEntidad.forEach((entidadId, deLaEntidad) ->
                particionar(deLaEntidad, MAXIMO_DONACIONES_POR_LOTE).forEach(grupo -> {
                    DonacionParaPlanificarDTO primera = grupo.getFirst();
                    paradas.add(new DetalleEntregaPlanificada(entidadId,
                            grupo.stream().map(DonacionParaPlanificarDTO::donacionId).toList(),
                            direccionDe(primera),
                            grupo.stream().mapToDouble(DonacionParaPlanificarDTO::pesoKgEstimado).sum(),
                            grupo.stream().mapToDouble(DonacionParaPlanificarDTO::volumenM3Estimado).sum()));
                }));
        return paradas;
    }

    // El lote se cierra cuando se llega al tope de donaciones o al de entregas.
    private List<List<DetalleEntregaPlanificada>> armarLotes(List<DetalleEntregaPlanificada> paradas) {
        List<List<DetalleEntregaPlanificada>> lotes = new ArrayList<>();
        List<DetalleEntregaPlanificada> lote = new ArrayList<>();
        int donacionesDelLote = 0;

        for (DetalleEntregaPlanificada parada : paradas) {
            boolean seLlenoDeDonaciones = donacionesDelLote + parada.cantidadDeDonaciones() > MAXIMO_DONACIONES_POR_LOTE;
            boolean seLlenoDeEntregas = lote.size() + 1 > MAXIMO_ENTREGAS_POR_LOTE;
            if (!lote.isEmpty() && (seLlenoDeDonaciones || seLlenoDeEntregas)) {
                lotes.add(lote);
                lote = new ArrayList<>();
                donacionesDelLote = 0;
            }
            lote.add(parada);
            donacionesDelLote += parada.cantidadDeDonaciones();
        }
        if (!lote.isEmpty()) {
            lotes.add(lote);
        }
        return lotes;
    }

    // El proveedor planifica cada solicitud sin saber de las otras: si un camión apareciera en
    // dos solicitudes de la misma jornada volvería con dos rutas que se pisan. Por eso cada
    // solicitud se queda con un grupo de hasta 10 camiones distintos y, cuando la flota de la
    // jornada se agota, los lotes que quedan van a las jornadas siguientes.
    private void enviarLotes(List<List<DetalleEntregaPlanificada>> lotes, List<Camion> camiones, int intento,
                             boolean aDemanda) {
        if (lotes.isEmpty()) {
            return;
        }
        List<List<Camion>> gruposDeCamiones = particionar(camiones, MAXIMO_CAMIONES_POR_LOTE);
        LocalDate primeraJornada = primeraJornadaLibre(aDemanda);
        int enviados = 0;

        for (int jornada = 0; jornada < jornadasAPlanificar && enviados < lotes.size(); jornada++) {
            LocalDate diaOperativo = primeraJornada.plusDays(jornada);
            for (List<Camion> grupo : gruposDeCamiones) {
                if (enviados == lotes.size()) {
                    break;
                }
                procesarLote(diaOperativo, grupo, lotes.get(enviados), intento);
                enviados++;
            }
        }

        if (enviados < lotes.size()) {
            int donacionesQueEsperan = lotes.stream().skip(enviados)
                    .flatMap(List::stream)
                    .mapToInt(DetalleEntregaPlanificada::cantidadDeDonaciones)
                    .sum();
            log.info("Se pidieron {} de {} lotes con {} camiones en {} jornadas; {} donaciones quedan en Asignación "
                            + "Realizada para la próxima corrida.",
                    enviados, lotes.size(), camiones.size(), jornadasAPlanificar, donacionesQueEsperan);
        }
    }

    private LocalDate primeraJornadaLibre(boolean aDemanda) {
        LocalDate hoy = LocalDate.now(reloj);
        return aDemanda && java.time.LocalTime.now(reloj).isBefore(FIN_JORNADA) ? hoy : hoy.plusDays(1);
    }

    private void procesarLote(LocalDate diaOperativo, List<Camion> camionesDelLote,
                              List<DetalleEntregaPlanificada> paradas, int intento) {
        List<PlanificacionExternaRequest.DeliveryRequest> entregas = new ArrayList<>();
        Map<String, DetalleEntregaPlanificada> detallesPorCodigo = new HashMap<>();

        for (DetalleEntregaPlanificada parada : paradas) {
            entregas.add(toDeliveryRequest(parada));
            detallesPorCodigo.put(parada.codigoDeEntrega(), parada);
        }

        List<PlanificacionExternaRequest.TruckRequest> camiones = camionesDelLote.stream()
                .map(this::toTruckRequest)
                .toList();

        log.info("Solicitando planificacion de rutas para el {}: {} entregas, {} donaciones, {} camiones.",
                diaOperativo, entregas.size(),
                paradas.stream().mapToInt(DetalleEntregaPlanificada::cantidadDeDonaciones).sum(), camiones.size());

        adapter.solicitarPlanificacion(construirDeposito(), construirVentanaOperativa(diaOperativo), diaOperativo,
                camiones, entregas, detallesPorCodigo, intento);
    }

    private PlanificacionExternaRequest.DeliveryRequest toDeliveryRequest(DetalleEntregaPlanificada parada) {
        Direccion direccion = parada.getDireccion();
        PlanificacionExternaRequest.DeliveryRequest entrega = new PlanificacionExternaRequest.DeliveryRequest();
        entrega.setDeliveryCode(parada.codigoDeEntrega());
        if (direccion.getLatitud() != null && direccion.getLongitud() != null) {
            entrega.setLatitude(direccion.getLatitud());
            entrega.setLongitude(direccion.getLongitud());
        } else {
            log.warn("La entidad {} no tiene coordenadas cargadas; se planifica con una posición aproximada al depósito.",
                    parada.getEntidadBeneficiariaId());
            entrega.setLatitude(jitterCoordenada(DEPOSITO_LATITUD, parada.getEntidadBeneficiariaId()));
            entrega.setLongitude(jitterCoordenada(DEPOSITO_LONGITUD, parada.getEntidadBeneficiariaId()));
        }
        entrega.setAddress(formatearDireccion(direccion));
        entrega.setWeightKg(Math.max(parada.getPesoKg(), 0.01));
        entrega.setVolumeM3(Math.max(parada.getVolumenM3(), 0.01));
        return entrega;
    }

    private Direccion direccionDe(DonacionParaPlanificarDTO d) {
        return new Direccion(d.calle(), d.altura(), d.piso(), d.departamento(), d.localidad(), d.provincia(),
                d.codPostal(), d.latitud(), d.longitud());
    }

    private PlanificacionExternaRequest.WarehouseRequest construirDeposito() {
        PlanificacionExternaRequest.WarehouseRequest deposito = new PlanificacionExternaRequest.WarehouseRequest();
        deposito.setLatitude(DEPOSITO_LATITUD);
        deposito.setLongitude(DEPOSITO_LONGITUD);
        deposito.setAddress(DEPOSITO_DIRECCION);
        return deposito;
    }

    private PlanificacionExternaRequest.TruckRequest toTruckRequest(Camion camion) {
        PlanificacionExternaRequest.TruckRequest camionRequest = new PlanificacionExternaRequest.TruckRequest();
        camionRequest.setTruckId(String.valueOf(camion.getIdCamion()));
        camionRequest.setWeightCapacityKg(camion.getCapacidadDeCarga());
        camionRequest.setVolumeCapacityM3(camion.getCapacidadVolumen());
        return camionRequest;
    }

    private PlanificacionExternaRequest.TimeWindowRequest construirVentanaOperativa(LocalDate dia) {
        java.time.LocalDateTime desde = dia.atTime(INICIO_JORNADA);
        java.time.LocalDateTime ahora = java.time.LocalDateTime.now(reloj);
        if (dia.equals(ahora.toLocalDate()) && ahora.isAfter(desde)) {
            desde = ahora.truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
                    .plusMinutes(10 - ahora.getMinute() % 10);
        }
        Instant inicio = desde.atZone(ZONA_OPERATIVA).toInstant();
        Instant fin = dia.atTime(FIN_JORNADA).atZone(ZONA_OPERATIVA).toInstant();

        PlanificacionExternaRequest.TimeWindowRequest ventana = new PlanificacionExternaRequest.TimeWindowRequest();
        ventana.setStart(DateTimeFormatter.ISO_INSTANT.format(inicio));
        ventana.setEnd(DateTimeFormatter.ISO_INSTANT.format(fin));
        return ventana;
    }

    private <T> List<List<T>> particionar(List<T> elementos, int tamanioMaximo) {
        List<List<T>> particiones = new ArrayList<>();
        for (int i = 0; i < elementos.size(); i += tamanioMaximo) {
            particiones.add(new ArrayList<>(elementos.subList(i, Math.min(elementos.size(), i + tamanioMaximo))));
        }
        return particiones;
    }

    private double jitterCoordenada(double base, Long entidadId) {
        return base + (entidadId % 100) * 0.001;
    }

    private String formatearDireccion(Direccion d) {
        return d.getCalle() + " " + d.getAltura() + ", " + d.getLocalidad() + ", " + d.getProvincia();
    }
}
