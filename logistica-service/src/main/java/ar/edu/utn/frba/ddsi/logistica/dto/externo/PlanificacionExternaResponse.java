package ar.edu.utn.frba.ddsi.logistica.dto.externo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PlanificacionExternaResponse(
        String requestId,
        String status
) {
}