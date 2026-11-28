package ar.edu.utn.frba.ddsi.donaciones.models.entities.segmentador;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;

import java.time.LocalDate;

public record ClaveSegmentacion(
            Subcategoria subcategoria,
            LocalDate fechaVencimiento,
            EstadoBien estado
) {
}