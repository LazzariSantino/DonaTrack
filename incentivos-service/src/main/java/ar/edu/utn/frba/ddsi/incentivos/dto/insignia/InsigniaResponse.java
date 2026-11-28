package ar.edu.utn.frba.ddsi.incentivos.dto.insignia;

import java.time.LocalDateTime;

public record InsigniaResponse(
        Long id,
        String nombre,
        String descripcion,
        String imagen,
        boolean visible,
        LocalDateTime obtenidaEn
) {
}
