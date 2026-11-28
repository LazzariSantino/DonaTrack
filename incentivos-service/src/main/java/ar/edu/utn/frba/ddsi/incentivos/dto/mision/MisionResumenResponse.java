package ar.edu.utn.frba.ddsi.incentivos.dto.mision;

import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaResponse;

public record MisionResumenResponse(
        Long id,
        String nombre,
        String descripcion,
        int objetivo,
        InsigniaResponse recompensa
) {
}
