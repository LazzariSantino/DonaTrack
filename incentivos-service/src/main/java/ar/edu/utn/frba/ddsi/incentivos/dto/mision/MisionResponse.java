package ar.edu.utn.frba.ddsi.incentivos.dto.mision;

import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaResponse;

import java.time.LocalDateTime;

public record MisionResponse(
        Long id,
        String nombre,
        String descripcion,
        int objetivo,
        InsigniaResponse insignia,
        LocalDateTime fechaCompletada
) {
}
