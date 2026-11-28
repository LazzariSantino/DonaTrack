package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.time.LocalDateTime;
import java.util.List;

public record EntregaFallidaEvent(
        String entregaId,
        Long entidadBeneficiariaId,
        List<Long> donacionIds,
        String motivo,
        LocalDateTime fechaHora,
        String responsable,
        String rolDelResponsable
) {}
