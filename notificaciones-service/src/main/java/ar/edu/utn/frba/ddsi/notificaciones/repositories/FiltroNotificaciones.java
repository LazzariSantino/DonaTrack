package ar.edu.utn.frba.ddsi.notificaciones.repositories;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;

import java.util.List;

// tipoPersona y personaId en null: las notificaciones de todos. motivos vacío: de
// cualquier motivo. GENERAL incluye a las notificaciones viejas, que no tienen motivo.
public record FiltroNotificaciones(String tipoPersona, Long personaId, List<MotivoNotificacion> motivos) {

    public FiltroNotificaciones {
        motivos = motivos == null ? List.of() : List.copyOf(motivos);
    }

    public boolean esDeUnaPersona() {
        return personaId != null;
    }
}
