package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.util.List;

public record EntregaPlanificadaEvent(
        String entregaId,
        Long entidadBeneficiariaId,
        List<Long> donacionIds,
        String responsable,
        String rolDelResponsable
) {}
