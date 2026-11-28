package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.time.LocalDateTime;
import java.util.List;

public record EntregaDevueltaEvent(
        String entregaId,
        List<Long> donacionIds,
        String motivo,
        LocalDateTime fechaHora,
        String responsable,
        String rolDelResponsable
) {}
