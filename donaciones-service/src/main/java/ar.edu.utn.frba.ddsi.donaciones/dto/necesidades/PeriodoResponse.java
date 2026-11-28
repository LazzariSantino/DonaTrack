package ar.edu.utn.frba.ddsi.donaciones.dto.necesidades;

import java.time.LocalDateTime;

public record PeriodoResponse(LocalDateTime inicio, LocalDateTime fin, double recibido, boolean completo) {
}
