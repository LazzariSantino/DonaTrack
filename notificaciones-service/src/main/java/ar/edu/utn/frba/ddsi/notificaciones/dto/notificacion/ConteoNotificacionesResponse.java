package ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion;

import java.util.Map;

// Cuántas notificaciones hay en una bandeja (o en todas), cuántas sin leer y cuántas de
// cada motivo, para los filtros del front sin traer las notificaciones.
public record ConteoNotificacionesResponse(long total, long sinLeer, Map<String, Long> porMotivo) {
}
