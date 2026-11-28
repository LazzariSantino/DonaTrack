package ar.edu.utn.frba.ddsi.front.dto.donante;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ImportacionCsvResponse(
        Long id,
        String archivo,
        boolean enCurso,
        LocalDateTime inicio,
        LocalDateTime fin,
        int totalDeFilas,
        int filasProcesadas,
        int creados,
        int actualizados,
        int errores,
        List<String> detalleErrores) {

    private static final Pattern ERROR = Pattern.compile("^Fila (\\d+) \\(([^)]*)\\): (.*)$", Pattern.DOTALL);

    public List<FilaConError> filasConError() {
        if (detalleErrores == null) {
            return List.of();
        }
        return detalleErrores.stream().map(FilaConError::de).toList();
    }

    public List<FilaConError> primerasFilasConError(int filas) {
        return this.filasConError().stream().limit(filas).toList();
    }

    public int porcentaje() {
        return totalDeFilas == 0 ? 100 : Math.min(100, filasProcesadas * 100 / totalDeFilas);
    }

    public Avance avance() {
        return new Avance(enCurso, filasProcesadas, totalDeFilas, this.porcentaje());
    }

    public record FilaConError(String fila, String correo, String motivo) {
        static FilaConError de(String detalle) {
            Matcher partes = ERROR.matcher(detalle);
            return partes.matches()
                    ? new FilaConError(partes.group(1), partes.group(2), partes.group(3))
                    : new FilaConError("—", "—", detalle);
        }
    }

    public record Avance(boolean enCurso, int filasProcesadas, int totalDeFilas, int porcentaje) {
    }
}
