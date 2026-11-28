package ar.edu.utn.frba.ddsi.front.dto.notificacion;

import java.util.Map;

// Cuántas notificaciones hay en una bandeja, cuántas sin leer y cuántas por motivo.
public record ConteoDeNotificaciones(long total, long sinLeer, Map<String, Long> porMotivo) {

    public static final ConteoDeNotificaciones VACIO = new ConteoDeNotificaciones(0, 0, Map.of());

    public ConteoDeNotificaciones {
        porMotivo = porMotivo == null ? Map.of() : porMotivo;
    }
}
