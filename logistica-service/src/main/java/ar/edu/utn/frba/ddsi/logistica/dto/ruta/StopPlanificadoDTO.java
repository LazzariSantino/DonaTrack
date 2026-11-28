package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StopPlanificadoDTO(
        Integer stopNumber,
        String deliveryCode,
        String estimatedArrivalTime
) {
}