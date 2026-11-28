package ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria;

import java.util.List;

public interface ConMensajesPendientes {

    List<MensajePendiente> getMensajesPendientes();

    default void encolar(MensajePendiente mensaje) {
        getMensajesPendientes().add(mensaje);
    }
}
