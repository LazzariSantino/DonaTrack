package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;

public record BienDonadoResponse(
        double cantidad,
        Unidad unidad,
        String descripcion,
        String foto) {
}
