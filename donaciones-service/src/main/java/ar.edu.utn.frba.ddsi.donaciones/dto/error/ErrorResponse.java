package ar.edu.utn.frba.ddsi.donaciones.dto.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        String error,
        String message,
        Instant timestamp,
        String campo
) {
    public ErrorResponse(String error, String message, Instant timestamp) {
        this(error, message, timestamp, null);
    }
}
