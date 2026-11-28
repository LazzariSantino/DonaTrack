package ar.edu.utn.frba.ddsi.donaciones.dto.entidad;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionResponse;

import java.util.List;

public record EntidadResponse(
        Long id,
        String tipo,
        String razonSocial,
        String calle,
        int altura,
        Integer piso,
        String departamento,
        String localidad,
        String provincia,
        String codPostal,
        String medioDeContacto,
        List<String> correosPersonasRepresentantes,
        Double latitud,
        Double longitud,
        List<DonacionResponse> donacionesRecibidas,
        String tipoMedioDeContacto) {
}
