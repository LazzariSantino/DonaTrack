package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import java.util.List;

public record DetallePersonaJuridica(
        String razonSocial,
        String tipo,
        String rubro,
        String cuit,
        List<RepresentanteResponse> representantes) implements DetalleDonante {
}
