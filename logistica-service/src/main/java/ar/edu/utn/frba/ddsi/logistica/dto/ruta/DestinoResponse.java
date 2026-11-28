package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;

public record DestinoResponse(
        DireccionDTO direccion,
        EntregaResponse entrega
) {
}