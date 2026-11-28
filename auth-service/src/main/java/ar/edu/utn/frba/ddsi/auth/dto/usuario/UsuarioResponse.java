package ar.edu.utn.frba.ddsi.auth.dto.usuario;

import ar.edu.utn.frba.ddsi.auth.dto.auth.PerfilResponse;

import java.util.List;

public record UsuarioResponse(
        Long id,
        String nombreDeUsuario,
        String email,
        List<PerfilResponse> perfiles
) {
}
