package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EntregaExitosaEvent(
        String entregaId,
        Long entidadBeneficiariaId,
        List<Long> donacionIds,
        String camionId,
        String camionPatente,
        LocalDateTime fechaHora
) {}