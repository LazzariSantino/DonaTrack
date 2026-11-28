package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EntregaNoAsignadaDTO(
        String deliveryCode,
        String reason
) {
}