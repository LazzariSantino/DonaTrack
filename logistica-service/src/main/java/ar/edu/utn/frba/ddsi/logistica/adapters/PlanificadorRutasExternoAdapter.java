package ar.edu.utn.frba.ddsi.logistica.adapters;

import ar.edu.utn.frba.ddsi.logistica.dto.ruta.EstadoPlanificadorResponse;

import io.micrometer.core.instrument.MeterRegistry;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.CallbackUrlRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.EstadoPlanificacionExternaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.PlanificacionExternaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.PlanificacionExternaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.EntregaNoAsignadaDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificadaDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.StopPlanificadoDTO;
import ar.edu.utn.frba.ddsi.logistica.exceptions.IntegracionException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.DetalleEntregaPlanificada;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.repositories.SolicitudPlanificacionRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class PlanificadorRutasExternoAdapter {

    private static final Logger logger = LoggerFactory.getLogger(PlanificadorRutasExternoAdapter.class);
    private static final int MAXIMO_ENTREGAS_POR_LOTE = 100;
    private static final int MAXIMO_CAMIONES_POR_LOTE = 10;

    private final RestTemplate clienteRest;
    private final SolicitudPlanificacionRepository solicitudPlanificacionRepository;
    private final ObjectMapper mapeador;
    private final ObjectProvider<PlanificadorRutasExternoAdapter> selfProvider;
    private final MeterRegistry metricas;

    @Value("${api.rutas.base-url}")
    private String baseUrl;

    @Value("${api.rutas.api-key}")
    private String apiKey;

    @Value("${api.rutas.client-secret}")
    private String clientSecret;

    // En true, no se llama al proveedor externo: se simula su respuesta contra el propio callback.
    @Value("${api.rutas.mock-enabled:false}")
    private boolean mockHabilitado;

    @Value("${server.port}")
    private String puertoPropio;

    // Sólo en modo mock: cuántas entregas del lote se devuelven sin asignar, para poder mostrar
    // la replanificación. 0 asigna todas.
    @Value("${api.rutas.mock-no-asignadas:0}")
    private int mockNoAsignadas;

    public PlanificadorRutasExternoAdapter(RestTemplate clienteRest,
                                            SolicitudPlanificacionRepository solicitudPlanificacionRepository,
                                            ObjectMapper mapeador,
                                            ObjectProvider<PlanificadorRutasExternoAdapter> selfProvider,
                                            MeterRegistry metricas) {
        this.clienteRest = clienteRest;
        this.solicitudPlanificacionRepository = solicitudPlanificacionRepository;
        this.mapeador = mapeador;
        this.selfProvider = selfProvider;
        this.metricas = metricas;
    }

    // Lotes mandados al planificador externo: enviado, simulado (modo mock) o fallido.
    private void contarLote(String resultado) {
        metricas.counter("donatrack.rutas.solicitudes", "resultado", resultado).increment();
    }

    @PostConstruct
    public void init() {
        if (mockHabilitado) {
            logger.warn("* MODO MOCK ACTIVO: la planificación de rutas no llama al proveedor externo,          *");
            logger.warn("* se simula una respuesta exitosa contra el propio webhook de callback.               *");
            return;
        }
        if (!StringUtils.hasText(baseUrl) || "default-base-url".equals(baseUrl)) {
            logger.warn("* ADVERTENCIA: La URL base (api.rutas.base-url) no esta configurada.                 *");
            logger.warn("* Configure la variable de entorno API_RUTAS_BASE_URL en produccion.                 *");
        }
        if (!StringUtils.hasText(apiKey) || "default-api-key".equals(apiKey)) {
            logger.warn("* ADVERTENCIA: La API Key (api.rutas.api-key) no esta configurada.                   *");
            logger.warn("* Registrate una vez en POST {}/groups y configura API_RUTAS_API_KEY.                *", baseUrl);
        }
    }

    public void solicitarPlanificacion(
            PlanificacionExternaRequest.WarehouseRequest warehouse,
            PlanificacionExternaRequest.TimeWindowRequest timeWindow,
            LocalDate diaOperativo,
            List<PlanificacionExternaRequest.TruckRequest> camiones,
            List<PlanificacionExternaRequest.DeliveryRequest> entregas,
            Map<String, DetalleEntregaPlanificada> detallesPorCodigoDeEntrega,
            int intento
    ) {
        if (entregas == null || entregas.isEmpty()) {
            logger.info("No hay donaciones pendientes para planificar en este momento.");
            return;
        }
        if (camiones == null || camiones.isEmpty()) {
            logger.warn("No hay camiones disponibles para planificar rutas, se aborta el envio.");
            return;
        }
        // Quién arma los lotes es el servicio; acá sólo se verifica que ninguno pase los topes
        // del proveedor antes de gastar una llamada que iba a volver con un 400.
        if (entregas.size() > MAXIMO_ENTREGAS_POR_LOTE || camiones.size() > MAXIMO_CAMIONES_POR_LOTE) {
            logger.error("El lote excede lo que acepta el proveedor ({} entregas de {} como máximo, {} camiones de {}), "
                            + "se descarta.", entregas.size(), MAXIMO_ENTREGAS_POR_LOTE, camiones.size(),
                    MAXIMO_CAMIONES_POR_LOTE);
            this.contarLote("fallido");
            return;
        }

        enviarLote(warehouse, timeWindow, diaOperativo, camiones, entregas, detallesPorCodigoDeEntrega, intento);
    }

    private void enviarLote(
            PlanificacionExternaRequest.WarehouseRequest warehouse,
            PlanificacionExternaRequest.TimeWindowRequest timeWindow,
            LocalDate diaOperativo,
            List<PlanificacionExternaRequest.TruckRequest> loteCamiones,
            List<PlanificacionExternaRequest.DeliveryRequest> loteEntregas,
            Map<String, DetalleEntregaPlanificada> detallesPorCodigoDeEntrega,
            int intento
    ) {
        String requestId = UUID.randomUUID().toString();

        Map<String, DetalleEntregaPlanificada> detallesDelLote = new HashMap<>();
        loteEntregas.forEach(entrega -> {
            DetalleEntregaPlanificada detalle = detallesPorCodigoDeEntrega.get(entrega.getDeliveryCode());
            if (detalle != null) {
                detallesDelLote.put(entrega.getDeliveryCode(), detalle);
            }
        });

        solicitudPlanificacionRepository.save(
                new SolicitudPlanificacion(requestId, detallesDelLote, diaOperativo, intento));

        if (mockHabilitado) {
            simularRespuestaExterna(requestId, loteCamiones, loteEntregas);
            this.contarLote("simulado");
            return;
        }

        PlanificacionExternaRequest loteRequest = new PlanificacionExternaRequest();
        loteRequest.setRequestId(requestId);
        loteRequest.setTimeWindow(timeWindow);
        loteRequest.setWarehouse(warehouse);
        loteRequest.setTrucks(loteCamiones);
        loteRequest.setDeliveries(loteEntregas);

        try {
            selfProvider.getObject().ejecutarEnvioHttp(requestId, loteRequest);
            this.contarLote("enviado");
        } catch (IntegracionException e) {
            this.contarLote("fallido");
            logger.warn("Lote requestId={} descartado, se continúa con los siguientes", requestId);
        }
    }

    // La excepción debe propagarse para que Spring Retry reintente; agotados los intentos cae en recuperarEnvioHttp.
    @Retryable(
            retryFor = RestClientException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000, multiplier = 2.0)
    )
    public void ejecutarEnvioHttp(String requestId, PlanificacionExternaRequest loteRequest) {
        HttpEntity<PlanificacionExternaRequest> entidadHttp = new HttpEntity<>(loteRequest, this.conApiKey());

        ResponseEntity<PlanificacionExternaResponse> respuesta = clienteRest.exchange(
                baseUrl + "/plan-route",
                HttpMethod.POST,
                entidadHttp,
                PlanificacionExternaResponse.class
        );

        logger.info("Lote de planificación enviado. requestId={} camiones={} entregas={} status={}",
                requestId, loteRequest.getTrucks().size(), loteRequest.getDeliveries().size(),
                respuesta.getBody() != null ? respuesta.getBody().status() : respuesta.getStatusCode());
    }

    @Recover
    public void recuperarEnvioHttp(RestClientException e, String requestId, PlanificacionExternaRequest loteRequest) {
        logger.error("El proveedor de rutas no respondió tras varios intentos. requestId={} entregas={}: {}",
                requestId, loteRequest.getDeliveries().size(), e.getMessage());
        marcarSolicitudFallida(requestId, "Proveedor de rutas inaccesible: " + e.getMessage());
        throw new IntegracionException("No se pudo enviar la solicitud de planificación " + requestId
                + " al proveedor de rutas: " + e.getMessage(), e);
    }

    public EstadoPlanificacionExternaResponse consultarEstado(String requestId) {
        return clienteRest.exchange(baseUrl + "/plan-route/" + requestId, HttpMethod.GET,
                new HttpEntity<>(this.conApiKey()), EstadoPlanificacionExternaResponse.class).getBody();
    }

    public RegistroGrupoResponse registrarGrupo(RegistroGrupoRequest registro) {
        return clienteRest.postForObject(baseUrl + "/groups", registro, RegistroGrupoResponse.class);
    }

    public CallbackUrlRequest cambiarCallback(String callbackUrl) {
        return clienteRest.exchange(baseUrl + "/groups/me", HttpMethod.PATCH,
                new HttpEntity<>(new CallbackUrlRequest(callbackUrl), this.conApiKey()), CallbackUrlRequest.class)
                .getBody();
    }

    public void consultarMotor() {
        clienteRest.getForEntity(baseUrl + "/health", String.class);
    }

    public boolean esMock() {
        return mockHabilitado;
    }

    public EstadoPlanificadorResponse estado() {
        if (mockHabilitado) {
            return new EstadoPlanificadorResponse("MOCK", true);
        }
        try {
            this.consultarMotor();
            return new EstadoPlanificadorResponse("EXTERNO", true);
        } catch (RestClientException e) {
            return new EstadoPlanificadorResponse("EXTERNO", false);
        }
    }

    public String urlDelMotor() {
        return baseUrl;
    }

    private HttpHeaders conApiKey() {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBearerAuth(apiKey);
        return cabeceras;
    }

    private void marcarSolicitudFallida(String requestId, String motivo) {
        solicitudPlanificacionRepository.findByRequestId(requestId).ifPresent(solicitud -> {
            solicitud.marcarFallida(motivo);
            solicitudPlanificacionRepository.save(solicitud);
        });
    }

    // Las entregas del lote repartidas entre los camiones del lote, sin ruta real detrás; se
    // manda firmada al propio callback, igual que lo haría el proveedor real. Con
    // api.rutas.mock-no-asignadas > 0 deja ese tanto de entregas sin asignar, para poder
    // mostrar la replanificación.
    private void simularRespuestaExterna(
            String requestId,
            List<PlanificacionExternaRequest.TruckRequest> loteCamiones,
            List<PlanificacionExternaRequest.DeliveryRequest> loteEntregas
    ) {
        Instant ahora = Instant.now();
        int sinAsignar = Math.min(Math.max(mockNoAsignadas, 0), loteEntregas.size());
        List<PlanificacionExternaRequest.DeliveryRequest> asignadas =
                loteEntregas.subList(0, loteEntregas.size() - sinAsignar);
        List<PlanificacionExternaRequest.DeliveryRequest> noAsignadas =
                loteEntregas.subList(loteEntregas.size() - sinAsignar, loteEntregas.size());

        Map<String, List<StopPlanificadoDTO>> paradasPorCamion = new LinkedHashMap<>();
        double[] pesoLibre = loteCamiones.stream().mapToDouble(PlanificacionExternaRequest.TruckRequest::getWeightCapacityKg).toArray();
        double[] volumenLibre = loteCamiones.stream().mapToDouble(PlanificacionExternaRequest.TruckRequest::getVolumeCapacityM3).toArray();
        List<PlanificacionExternaRequest.DeliveryRequest> sinLugar = new ArrayList<>();
        for (PlanificacionExternaRequest.DeliveryRequest entrega : asignadas) {
            int camion = 0;
            while (camion < loteCamiones.size()
                    && (pesoLibre[camion] < entrega.getWeightKg() || volumenLibre[camion] < entrega.getVolumeM3())) {
                camion++;
            }
            if (camion == loteCamiones.size()) {
                sinLugar.add(entrega);
                continue;
            }
            pesoLibre[camion] -= entrega.getWeightKg();
            volumenLibre[camion] -= entrega.getVolumeM3();
            List<StopPlanificadoDTO> paradas = paradasPorCamion.computeIfAbsent(loteCamiones.get(camion).getTruckId(),
                    id -> new ArrayList<>());
            paradas.add(new StopPlanificadoDTO(
                    paradas.size() + 1,
                    entrega.getDeliveryCode(),
                    ahora.plusSeconds((paradas.size() + 1) * 900L).toString()
            ));
        }

        List<RutaPlanificadaDTO> rutas = paradasPorCamion.entrySet().stream()
                .map(porCamion -> new RutaPlanificadaDTO(
                        porCamion.getKey(),
                        "MOCK-" + requestId + "-" + porCamion.getKey(),
                        ahora.toString(),
                        ahora.plusSeconds(porCamion.getValue().size() * 900L).toString(),
                        0.0,
                        0.0,
                        porCamion.getValue()
                ))
                .toList();

        List<EntregaNoAsignadaDTO> sinRuta = java.util.stream.Stream.concat(sinLugar.stream(), noAsignadas.stream())
                .map(entrega -> new EntregaNoAsignadaDTO(entrega.getDeliveryCode(), "Capacity exceeded"))
                .toList();

        RutaPlanificacionCallbackRequest callback = new RutaPlanificacionCallbackRequest(
                UUID.randomUUID().toString(),
                "routing.completed",
                requestId,
                ahora.toString(),
                new RutaPlanificacionCallbackRequest.CallbackData(rutas, sinRuta),
                null
        );

        try {
            String cuerpo = mapeador.writeValueAsString(callback);
            String firma = firmar(cuerpo);

            HttpHeaders cabeceras = new HttpHeaders();
            cabeceras.set("X-Signature", firma);
            HttpEntity<String> entidadHttp = new HttpEntity<>(cuerpo, cabeceras);

            clienteRest.exchange(
                    "http://localhost:" + puertoPropio + "/logistica-service/rutas/callback",
                    HttpMethod.POST,
                    entidadHttp,
                    Void.class
            );

            logger.info("Mock: callback de planificación simulado. requestId={} rutas={} entregas={} sinAsignar={}",
                    requestId, rutas.size(), asignadas.size(), sinRuta.size());

        } catch (Exception e) {
            logger.error("Error al simular la respuesta del proveedor externo. requestId={}", requestId, e);
            marcarSolicitudFallida(requestId, e.getMessage());
        }
    }

    private String firmar(String cuerpo) throws java.security.NoSuchAlgorithmException, java.security.InvalidKeyException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(clientSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hashBytes = mac.doFinal(cuerpo.getBytes(StandardCharsets.UTF_8));

        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return "sha256=" + hexString;
    }
}
