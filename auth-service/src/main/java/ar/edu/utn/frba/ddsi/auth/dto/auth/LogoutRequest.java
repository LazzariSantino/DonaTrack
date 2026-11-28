package ar.edu.utn.frba.ddsi.auth.dto.auth;

public record LogoutRequest(
        String refreshToken
) {
}
