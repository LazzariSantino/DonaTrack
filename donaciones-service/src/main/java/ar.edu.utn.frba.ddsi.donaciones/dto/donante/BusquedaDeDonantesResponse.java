package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import java.util.List;

public record BusquedaDeDonantesResponse(List<DonanteResponse> donantes, long coincidencias) {
}
