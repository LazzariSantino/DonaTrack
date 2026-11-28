package ar.edu.utn.frba.ddsi.incentivos.dto.mision;

import java.util.List;

public record ProgresoCategoriaResponse(
        String categoriaActual,
        String proximaCategoria,
        int totalMisiones,
        List<MisionResponse> completadas,
        MisionEnCursoResponse enCurso,
        List<MisionResumenResponse> pendientes
) {
}
