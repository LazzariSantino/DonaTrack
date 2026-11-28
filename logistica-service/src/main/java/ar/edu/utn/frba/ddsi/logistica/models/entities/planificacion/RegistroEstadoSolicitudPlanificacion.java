package ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion;

import dev.morphia.annotations.Embedded;
import lombok.Getter;

import java.time.LocalDateTime;

@Embedded
@Getter
public class RegistroEstadoSolicitudPlanificacion {
    private final EstadoSolicitudPlanificacion estado;
    private final LocalDateTime timestamp;

    protected RegistroEstadoSolicitudPlanificacion() {
        this.estado = null;
        this.timestamp = null;
    }

    public RegistroEstadoSolicitudPlanificacion(EstadoSolicitudPlanificacion estado, LocalDateTime timestamp) {
        this.estado = estado;
        this.timestamp = timestamp;
    }
}
