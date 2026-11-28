package ar.edu.utn.frba.ddsi.auth.dto.usuario;

public record UsuarioCreateRequest(
        String nombreDeUsuario,
        String email,
        String contrasenia,
        String rol,
        Long personaId,
        String idTokenDeGoogle
) {
}
