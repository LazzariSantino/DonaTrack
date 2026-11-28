package ar.edu.utn.frba.ddsi.logistica.health;

import ar.edu.utn.frba.ddsi.logistica.adapters.PlanificadorRutasExternoAdapter;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component("planificadorRutas")
public class PlanificadorRutasHealthIndicator implements HealthIndicator {
    private static final Status NO_RESPONDE = new Status("NO_RESPONDE", "El motor de rutas no contestó");

    private final PlanificadorRutasExternoAdapter planificador;

    public PlanificadorRutasHealthIndicator(PlanificadorRutasExternoAdapter planificador) {
        this.planificador = planificador;
    }

    @Override
    public Health health() {
        if (planificador.esMock()) {
            return Health.up().withDetail("modo", "mock: no se consulta al proveedor").build();
        }
        try {
            planificador.consultarMotor();
            return Health.up().withDetail("motor", planificador.urlDelMotor()).build();
        } catch (RestClientException e) {
            return Health.status(NO_RESPONDE)
                    .withDetail("motor", planificador.urlDelMotor())
                    .withDetail("error", e.getMostSpecificCause().toString())
                    .build();
        }
    }
}
