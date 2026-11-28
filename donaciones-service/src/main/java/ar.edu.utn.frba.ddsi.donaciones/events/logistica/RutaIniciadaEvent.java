package ar.edu.utn.frba.ddsi.donaciones.events.logistica;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RutaIniciadaEvent(String idRuta, List<Long> donacionesIds, String responsable, String rolDelResponsable) {
}
