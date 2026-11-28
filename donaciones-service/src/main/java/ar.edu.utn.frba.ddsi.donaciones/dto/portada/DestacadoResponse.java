package ar.edu.utn.frba.ddsi.donaciones.dto.portada;

import java.time.LocalDateTime;

public record DestacadoResponse(Long id, Long donacionId, String titulo, String descripcion, String lugar,
                                String foto, LocalDateTime fechaDeEntrega, LocalDateTime fechaDestacado) {
}
