package ar.edu.utn.frba.ddsi.logistica.controllers;

import ar.edu.utn.frba.ddsi.logistica.adapters.PlanificadorRutasExternoAdapter;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.EstadoPlanificadorResponse;

import ar.edu.utn.frba.ddsi.logistica.dto.externo.CallbackUrlRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.SolicitudPlanificacionResponse;
import ar.edu.utn.frba.ddsi.logistica.services.PlanificacionRutasService;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import ar.edu.utn.frba.ddsi.logistica.webhook.ValidadorWebhookService;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/logistica-service/rutas")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class RutaController {

    private static final Logger logger = LoggerFactory.getLogger(RutaController.class);

    private final RutaService rutaService;
    private final ValidadorWebhookService validadorWebhookService;
    private final ObjectMapper mapeador;
    private final PlanificacionRutasService planificacionRutasService;
    private final PlanificadorRutasExternoAdapter planificador;

    public RutaController(RutaService rutaService, ValidadorWebhookService validadorWebhookService,
                           ObjectMapper mapeador, PlanificacionRutasService planificacionRutasService,
                           PlanificadorRutasExternoAdapter planificador) {
        this.rutaService = rutaService;
        this.validadorWebhookService = validadorWebhookService;
        this.mapeador = mapeador;
        this.planificacionRutasService = planificacionRutasService;
        this.planificador = planificador;
    }

    @GetMapping("/planificador")
    public EstadoPlanificadorResponse estadoDelPlanificador() {
        return planificador.estado();
    }

    @GetMapping
    public List<RutaResponse> getAll() {
        return rutaService.getAll();
    }

    @GetMapping("/{id}")
    public RutaResponse getById(@PathVariable String id) {
        return rutaService.findById(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void descartar(@PathVariable String id) {
        rutaService.descartar(id);
    }

    @GetMapping("/por-camion/{camionId}")
    public List<RutaResponse> historialDeCamion(@PathVariable String camionId) {
        return rutaService.historialDeCamion(camionId);
    }

    @PostMapping("/callback")
    // Lo llama el proveedor de rutas: no trae token, se autentica con la firma X-Signature.
    @PreAuthorize("permitAll()")
    public ResponseEntity<Void> recibirPlanificacion(
            @RequestBody String cuerpoPeticion,
            @RequestHeader(value = "X-Signature", required = false) String firma) {

        if (firma == null || !validadorWebhookService.validarFirma(cuerpoPeticion, firma)) {
            logger.error("Webhook rechazado: Firma inválida o ausente.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            RutaPlanificacionCallbackRequest request = mapeador.readValue(cuerpoPeticion, RutaPlanificacionCallbackRequest.class);
            rutaService.recibirPlanificacion(request);
        } catch (Exception e) {
            logger.error("Error al procesar el JSON del webhook", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/iniciar")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosLogistica.esChoferDeLaRuta(#id)")
    public RutaResponse iniciarRuta(@PathVariable String id) {
        return rutaService.iniciarRuta(id);
    }

    @PostMapping("/planificar-ahora")
    public ResponseEntity<Void> planificarAhora() {
        logger.info("Disparando manualmente la planificación de rutas del día");
        planificacionRutasService.planificarAhora();
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/registrar-grupo")
    public RegistroGrupoResponse registrarGrupo(@RequestBody RegistroGrupoRequest request) {
        return planificacionRutasService.registrarGrupo(request);
    }

    @PutMapping("/callback-url")
    public CallbackUrlRequest cambiarCallback(@RequestBody CallbackUrlRequest request) {
        return planificacionRutasService.cambiarCallback(request == null ? null : request.callbackUrl());
    }

    // Auditoría: qué se pidió y en qué quedó, aunque el proveedor nunca haya contestado.
    @GetMapping("/solicitudes-planificacion")
    public List<SolicitudPlanificacionResponse> getSolicitudesPlanificacion() {
        return planificacionRutasService.listarSolicitudes().stream()
                .map(s -> new SolicitudPlanificacionResponse(
                        s.getRequestId(), s.getFechaCreacion(), s.getEstado(), s.getMotivoFallo(),
                        s.getFechaPlanificada(), s.getCodigosNoAsignados(), s.getHistorialEstados()))
                .toList();
    }
}