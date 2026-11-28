package ar.edu.utn.frba.ddsi.auth.dto.auth;

public record LoginRequest(
        String nombreDeUsuario,
        String contrasenia
) {
}
