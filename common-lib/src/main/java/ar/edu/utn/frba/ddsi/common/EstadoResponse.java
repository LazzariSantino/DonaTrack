package ar.edu.utn.frba.ddsi.common;

import java.time.LocalDateTime;

public record EstadoResponse(
        String estado,
        String servicio,
        int codigo,
        LocalDateTime timestamp
) {
}
