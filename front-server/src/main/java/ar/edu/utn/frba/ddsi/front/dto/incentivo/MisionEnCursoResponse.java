package ar.edu.utn.frba.ddsi.front.dto.incentivo;

public record MisionEnCursoResponse(
        Long id,
        String nombre,
        String descripcion,
        int objetivo,
        int progreso,
        InsigniaResponse recompensa) {

    public int porcentaje() {
        if (objetivo <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round(progreso * 100.0 / objetivo));
    }

    public int restante() {
        return Math.max(0, objetivo - progreso);
    }
}
