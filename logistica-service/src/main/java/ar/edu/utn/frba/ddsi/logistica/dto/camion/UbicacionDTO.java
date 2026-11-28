package ar.edu.utn.frba.ddsi.logistica.dto.camion;

import java.time.LocalDateTime;

public record UbicacionDTO(
        Double latitud,
        Double longitud,
        Double velocidad,
        LocalDateTime timestamp
) {
}
