package ar.edu.utn.frba.ddsi.donaciones.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DonacionAsignadaEvent(
        Long idDonacion,
        Long idEntidad,
        Long idDonante,
        String nombreEntidad,
        String descripcionNecesidad,
        String medioContactoDonante,
        String valorContactoDonante,
        String medioContactoEntidad,
        String valorContactoEntidad,
        LocalDateTime fechaAsignacion,
        List<String> correosRepresentantesEntidad
) {
}
