package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DonanteImportadoEvent(
        Long idDonante,
        String nombre,
        String medioContacto,
        String valorContacto,
        String invitacion
) {
}
