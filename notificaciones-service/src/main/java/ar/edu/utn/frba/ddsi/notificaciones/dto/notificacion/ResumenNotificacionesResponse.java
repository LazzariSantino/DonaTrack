package ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion;

import java.util.List;

public record ResumenNotificacionesResponse(
        long noLeidas,
        List<NotificacionResponse> ultimas
) {
}
