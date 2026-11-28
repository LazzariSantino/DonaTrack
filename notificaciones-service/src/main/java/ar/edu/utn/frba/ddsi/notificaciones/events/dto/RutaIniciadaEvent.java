package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RutaIniciadaEvent(
        String idRuta,
        String camionId,
        List<Long> entidadesBeneficiariasIds,
        List<Long> donacionesIds,
        List<EntregaEnCamino> entregas
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EntregaEnCamino(Long entidadBeneficiariaId, List<Long> donacionIds, String tokenDeSeguimiento) {
    }
}
