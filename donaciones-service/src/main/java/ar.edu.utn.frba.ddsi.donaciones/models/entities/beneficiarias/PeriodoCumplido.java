package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import java.time.LocalDateTime;

public record PeriodoCumplido(LocalDateTime inicio, LocalDateTime fin, double recibido, boolean completo) {
}
