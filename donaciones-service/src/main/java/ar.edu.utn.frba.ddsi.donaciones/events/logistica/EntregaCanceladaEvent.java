package ar.edu.utn.frba.ddsi.donaciones.events.logistica;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EntregaCanceladaEvent(String entregaId, List<Long> donacionIds, String responsable, String rolDelResponsable) {
}
