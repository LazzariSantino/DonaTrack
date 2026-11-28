package ar.edu.utn.frba.ddsi.front.dto.notificacion;

import java.util.List;

public record ResumenNotificacionesResponse(long noLeidas, List<NotificacionResponse> ultimas) {

    public static final ResumenNotificacionesResponse VACIO =
            new ResumenNotificacionesResponse(0, List.of());

    public boolean hayAlguna() {
        return ultimas != null && !ultimas.isEmpty();
    }

    public String resumenEnPalabras() {
        return noLeidas == 1 ? "1 sin leer" : noLeidas + " sin leer";
    }
}
