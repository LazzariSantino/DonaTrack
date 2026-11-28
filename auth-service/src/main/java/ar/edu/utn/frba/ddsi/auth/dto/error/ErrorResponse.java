package ar.edu.utn.frba.ddsi.auth.dto.error;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp
) {
}
