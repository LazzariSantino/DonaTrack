package ar.edu.utn.frba.ddsi.auth.mappers;

import ar.edu.utn.frba.ddsi.auth.dto.auth.PerfilResponse;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapper {
    // El hash de la contraseña no sale nunca del servicio.
    public UsuarioResponse toResponse(Usuario usuario) {
        if (usuario == null) return null;
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombreDeUsuario(),
                usuario.getEmail(),
                usuario.getPerfiles().stream()
                        .map(perfil -> new PerfilResponse(perfil.getRol().name(), perfil.getPersonaId()))
                        .toList()
        );
    }
}
