package ar.edu.utn.frba.ddsi.front.dto.incentivo;

import java.util.List;

public record ProgresoCategoriaResponse(
        String categoriaActual,
        String proximaCategoria,
        int totalMisiones,
        List<MisionResponse> completadas,
        MisionEnCursoResponse enCurso,
        List<MisionResumenResponse> pendientes) {

    public int cuantasCompletadas() {
        return completadas == null ? 0 : completadas.size();
    }

    public int porcentajeDeLaCategoria() {
        if (totalMisiones <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round(this.cuantasCompletadas() * 100.0 / totalMisiones));
    }
}
