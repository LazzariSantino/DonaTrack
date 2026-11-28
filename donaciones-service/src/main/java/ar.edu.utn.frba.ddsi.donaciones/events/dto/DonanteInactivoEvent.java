package ar.edu.utn.frba.ddsi.donaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DonanteInactivoEvent(
        Long idDonante,
        String medioContacto,
        String valorContacto,
        Integer diasInactivo,
        LocalDateTime fechaDeteccion
) {
}
