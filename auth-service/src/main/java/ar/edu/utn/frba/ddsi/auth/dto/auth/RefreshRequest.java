package ar.edu.utn.frba.ddsi.auth.dto.auth;

public record RefreshRequest(
        String refreshToken,
        String rol
) {
}
