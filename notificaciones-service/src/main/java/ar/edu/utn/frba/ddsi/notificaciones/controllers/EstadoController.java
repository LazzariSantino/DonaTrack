package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.common.EstadoResponse;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.health.contributor.Status;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/estado")
public class EstadoController {
    private static final String SERVICIO = "notificaciones-service";

    private final HealthEndpoint healthEndpoint;

    public EstadoController(HealthEndpoint healthEndpoint) {
        this.healthEndpoint = healthEndpoint;
    }

    @GetMapping
    public ResponseEntity<EstadoResponse> estado() {
        Status estado = healthEndpoint.health().getStatus();
        boolean operativo = Status.UP.equals(estado);

        HttpStatus codigo = operativo ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;

        return ResponseEntity.status(codigo).body(new EstadoResponse(
                operativo ? "ok" : "error",
                SERVICIO,
                codigo.value(),
                LocalDateTime.now()
        ));
    }
}
