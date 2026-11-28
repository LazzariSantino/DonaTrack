package ar.edu.utn.frba.ddsi.donaciones.dto.entidad;

import java.util.List;

public record EntidadConContactoResponse(
        Long entidadId,
        String medioDeContacto,
        String destinatario,
        String nombreEntidad,
        List<String> correosRepresentantes
) {}
