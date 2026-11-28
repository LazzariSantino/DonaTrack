package ar.edu.utn.frba.ddsi.front.dto.necesidad;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record PeriodoResponse(LocalDateTime inicio, LocalDateTime fin, double recibido, boolean completo) {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // "18/11/2026 al 24/11/2026"
    public String rango() {
        return inicio.format(DIA) + " al " + fin.minusDays(1).format(DIA);
    }
}
