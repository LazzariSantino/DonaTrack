package ar.edu.utn.frba.ddsi.incentivos.events.dto;

import java.time.LocalDateTime;

public record CambioCategoriaEvent(
        Long idDonante,
        String medioContacto,
        String valorContacto,
        String nombreCategoriaAnterior,
        String nombreCategoriaNueva,
        LocalDateTime fechaCambio
) {
}
