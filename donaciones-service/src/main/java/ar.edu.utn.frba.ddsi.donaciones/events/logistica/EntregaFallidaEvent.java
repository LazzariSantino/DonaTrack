package ar.edu.utn.frba.ddsi.donaciones.events.logistica;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EntregaFallidaEvent(String entregaId, Long entidadBeneficiariaId, List<Long> donacionIds, String motivo, String responsable, String rolDelResponsable) {
}
