package ar.edu.utn.frba.ddsi.auth.repositories;

import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;

import java.util.Optional;

public interface UsuarioRepository {
    Optional<Usuario> findByNombreDeUsuario(String nombreDeUsuario);
    boolean existsByNombreDeUsuario(String nombreDeUsuario);
    boolean existsByEmail(String email);
    Optional<Usuario> findByGoogleId(String googleId);
    Usuario save(Usuario usuario);
    Optional<Usuario> findByPerfil(Rol rol, Long personaId);
    void delete(Usuario usuario);
}
