package ar.edu.utn.frba.ddsi.logistica.models.entities.traslado;

import dev.morphia.annotations.Embedded;
import lombok.Getter;

import java.time.Duration;
import java.time.LocalDateTime;

@Embedded
@Getter
public class Ubicacion {
    public static final Duration DESFASAJE_PERMITIDO = Duration.ofMinutes(5);

    private final Double latitud;
    private final Double longitud;
    private final Double velocidad;
    private final LocalDateTime timestamp;

    protected Ubicacion() {
        this.latitud = null;
        this.longitud = null;
        this.velocidad = null;
        this.timestamp = null;
    }

    public Ubicacion(Double latitud, Double longitud, Double velocidad, LocalDateTime timestamp) {
        this.latitud = latitud;
        this.longitud = longitud;
        this.velocidad = velocidad;
        this.timestamp = timestamp;
    }

    // Más adelante que la tolerancia para relojes adelantados: el dato no es confiable (por
    // ejemplo, se guardó con otro huso horario).
    public boolean esDelFuturo() {
        return timestamp != null && timestamp.isAfter(LocalDateTime.now().plus(DESFASAJE_PERMITIDO));
    }
}
