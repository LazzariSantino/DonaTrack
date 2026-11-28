package ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion;

import java.time.LocalDateTime;

public record EstadoNotificacionResponse(
        Long id,
        String tipo,
        LocalDateTime horaDeEstado,
        String detalle
) {
}
