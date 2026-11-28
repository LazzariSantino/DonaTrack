package ar.edu.utn.frba.ddsi.front.dto.necesidad;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;

import java.time.LocalDateTime;

public record AsignacionResponse(DonacionResponse donacion, LocalDateTime fechaDeAsignacion) {
}
