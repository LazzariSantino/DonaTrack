package ar.edu.utn.frba.ddsi.logistica.dto.entrega;

import java.time.LocalDateTime;

public record FotoEntregaResponse(String url, LocalDateTime fechaSubida) {
}
