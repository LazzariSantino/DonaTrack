package ar.edu.utn.frba.ddsi.front.dto.incentivo;

public record MisionResumenResponse(
        Long id,
        String nombre,
        String descripcion,
        int objetivo,
        InsigniaResponse recompensa) {
}
