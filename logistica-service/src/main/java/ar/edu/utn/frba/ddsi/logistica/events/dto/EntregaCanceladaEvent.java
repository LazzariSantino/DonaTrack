package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.time.LocalDateTime;
import java.util.List;

public record EntregaCanceladaEvent(
        String entregaId,
        List<Long> donacionIds,
        LocalDateTime fechaHora,
        String responsable,
        String rolDelResponsable
) {}
