package ar.edu.utn.frba.ddsi.auth.dto.auth;

public record CambioPerfilRequest(
        String refreshToken,
        String rol
) {
}
