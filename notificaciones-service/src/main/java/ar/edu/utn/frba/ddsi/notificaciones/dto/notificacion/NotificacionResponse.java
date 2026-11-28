package ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion;

import java.time.LocalDateTime;
import java.util.List;

public record NotificacionResponse(
        Long id,
        String medio,
        String destinatario,
        String mensaje,
        String motivo,
        Long personaId,
        String tipoPersona,
        boolean leida,
        LocalDateTime fecha,
        EstadoNotificacionResponse estadoActual,
        List<EstadoNotificacionResponse> historialNotificaciones
) {
}
