package ar.edu.utn.frba.ddsi.logistica.models.entities.entregas;

import dev.morphia.annotations.Embedded;
import lombok.Getter;

import java.time.LocalDateTime;

@Embedded
@Getter
public class RegistroEstadoEntrega {
    private final EstadoEntrega estado;
    private final LocalDateTime timestamp;

    protected RegistroEstadoEntrega() {
        this.estado = null;
        this.timestamp = null;
    }

    public RegistroEstadoEntrega(EstadoEntrega estado, LocalDateTime timestamp) {
        this.estado = estado;
        this.timestamp = timestamp;
    }
}
