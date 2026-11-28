package ar.edu.utn.frba.ddsi.donaciones.dto.importaciones;

import java.time.LocalDateTime;
import java.util.List;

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
        List<String> detalleErrores
) {
}
