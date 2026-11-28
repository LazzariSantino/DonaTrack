package ar.edu.utn.frba.ddsi.front.dto.logistica;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record UbicacionResponse(Double latitud, Double longitud, Double velocidad, LocalDateTime timestamp) {

    private static final DateTimeFormatter DIA_Y_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private static final Duration SIN_SENAL = Duration.ofMinutes(15);

    public boolean estaEnMovimiento() {
        return velocidad != null && velocidad > 1;
    }

    public boolean dejoDeReportar() {
        return timestamp == null || timestamp.isBefore(LocalDateTime.now().minus(SIN_SENAL));
    }

    public static String marchaDe(UbicacionResponse ubicacion) {
        if (ubicacion == null || ubicacion.dejoDeReportar()) {
            return "Sin señal";
        }
        return ubicacion.estaEnMovimiento() ? "En movimiento" : "Detenido";
    }

    public static String claseDeLaMarchaDe(UbicacionResponse ubicacion) {
        if (ubicacion == null || ubicacion.dejoDeReportar()) {
            return "p-mute";
        }
        return ubicacion.estaEnMovimiento() ? "p-ok" : "p-warn";
    }

    public static String reporteDe(UbicacionResponse ubicacion) {
        if (ubicacion == null || ubicacion.timestamp() == null) {
            return "Todavía no reportó su posición";
        }
        return "Reportó el " + DIA_Y_HORA.format(ubicacion.timestamp());
    }

    public static String horaDe(UbicacionResponse ubicacion) {
        return ubicacion == null || ubicacion.timestamp() == null ? "—" : HORA.format(ubicacion.timestamp());
    }
}
