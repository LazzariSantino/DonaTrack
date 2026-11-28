package ar.edu.utn.frba.ddsi.front.dto.logistica;

import java.time.LocalDateTime;

public record FotoEntregaResponse(String url, LocalDateTime fechaSubida) {
}
