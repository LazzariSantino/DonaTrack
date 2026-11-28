package ar.edu.utn.frba.ddsi.incentivos.events.dto;

import java.time.LocalDateTime;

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
        String urlImagenInsignia,
        LocalDateTime fechaCompletada
) {
}
