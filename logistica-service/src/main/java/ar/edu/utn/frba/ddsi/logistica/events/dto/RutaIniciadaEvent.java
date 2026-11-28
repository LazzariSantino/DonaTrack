package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.util.List;

public record RutaIniciadaEvent(
        String idRuta,
        String camionId,
        List<Long> entidadesBeneficiariasIds,
        List<Long> donacionesIds,
        List<EntregaEnCamino> entregas,
        String responsable,
        String rolDelResponsable
) {
    public record EntregaEnCamino(Long entidadBeneficiariaId, List<Long> donacionIds, String tokenDeSeguimiento) {
    }
}
