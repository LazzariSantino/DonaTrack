package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@JsonIgnoreProperties(ignoreUnknown = true)
public record MisionCompletadaEvent(
        Long idDonante,
        String medioContacto,
        String valorContacto,
        Long idMision,
        String nombreMision,
        String descripcionMision,
        Long idInsignia,
        String nombreInsignia,
        String descripcionInsignia,
        String urlImagenInsignia
) {
}
