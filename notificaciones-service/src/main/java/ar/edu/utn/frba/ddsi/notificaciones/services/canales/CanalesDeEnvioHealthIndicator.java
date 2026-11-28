package ar.edu.utn.frba.ddsi.notificaciones.services.canales;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("canales")
public class CanalesDeEnvioHealthIndicator implements HealthIndicator {
    private final CanalesDeEnvio canales;

    public CanalesDeEnvioHealthIndicator(CanalesDeEnvio canales) {
        this.canales = canales;
    }

    @Override
    public Health health() {
        return Health.up().withDetails(canales.estados()).build();
    }
}
