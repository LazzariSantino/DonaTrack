package ar.edu.utn.frba.ddsi.front.dto.donante;

import java.util.List;

public record BusquedaDeDonantes(List<DonanteResponse> donantes, long coincidencias) {
}
