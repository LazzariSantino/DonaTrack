package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DonanteInactivoEvent(
        Long idDonante,
        String medioContacto,
        String valorContacto,
        Integer diasInactivo
) {
}
