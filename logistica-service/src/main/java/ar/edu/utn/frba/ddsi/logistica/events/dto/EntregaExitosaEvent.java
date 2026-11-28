package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.time.LocalDateTime;
import java.util.List;

public record EntregaExitosaEvent(
        String entregaId,
        Long entidadBeneficiariaId,
        List<Long> donacionIds,
        String camionId,
        String camionPatente,
        LocalDateTime fechaHora,
        String responsable,
        String rolDelResponsable
) {}
