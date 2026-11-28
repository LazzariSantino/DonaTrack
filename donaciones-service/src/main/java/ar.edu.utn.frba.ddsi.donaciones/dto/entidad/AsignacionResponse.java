package ar.edu.utn.frba.ddsi.donaciones.dto.entidad;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionResponse;

import java.time.LocalDateTime;

public record AsignacionResponse(
        DonacionResponse donacion,
        LocalDateTime fechaDeAsignacion) {
}
