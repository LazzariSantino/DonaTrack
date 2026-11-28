package ar.edu.utn.frba.ddsi.front.dto.incentivo;

import java.time.LocalDateTime;

public record MisionResponse(
        Long id,
        String nombre,
        String descripcion,
        int objetivo,
        InsigniaResponse insignia,
        LocalDateTime fechaCompletada) {
}
