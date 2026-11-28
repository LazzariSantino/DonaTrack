package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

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
