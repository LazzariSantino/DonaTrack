package ar.edu.utn.frba.ddsi.logistica.dto.entrega;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.UbicacionDTO;

import java.time.LocalDateTime;
import java.util.List;

public record EntregaResponse(
        String id,
        Long entidadBeneficiariaId,
        String camionId,
        String estado,
        String motivoFallo,
        List<Long> donacionIds,
        UbicacionDTO ubicacionCamion,
        List<FotoEntregaResponse> fotos,
        String tokenDeSeguimiento,
        LocalDateTime fechaDelEstado
) {
}