package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CargaRegistradaEvent(
        Long cargaId,
        Long donanteId,
        String nombreDonante,
        String contactoDonante,
        String medio,
        List<String> detalleDeBienes,
        Integer cantidadDeDonaciones
) {
}
