package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.CargaDonacionResumenResponse;

import java.util.List;

public record DonanteResponse(
        Long id,
        String medioDeContacto,
        DetalleDonante detalle,
        List<CargaDonacionResumenResponse> donaciones,
        List<MedioDeContactoResponse> mediosDeContacto) {
}
