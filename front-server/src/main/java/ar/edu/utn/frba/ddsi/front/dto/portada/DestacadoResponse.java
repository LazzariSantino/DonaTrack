package ar.edu.utn.frba.ddsi.front.dto.portada;

import java.time.LocalDateTime;

public record DestacadoResponse(Long id, Long donacionId, String titulo, String descripcion, String lugar,
                                String foto, LocalDateTime fechaDeEntrega, LocalDateTime fechaDestacado) {
}
