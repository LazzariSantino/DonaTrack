package ar.edu.utn.frba.ddsi.donaciones.dto.entidad;

import java.util.Map;

public record ResumenEntidadesResponse(long total, Map<String, Long> porTipo) {
}
