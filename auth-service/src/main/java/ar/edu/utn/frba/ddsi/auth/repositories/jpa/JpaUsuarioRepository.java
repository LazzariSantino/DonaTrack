package ar.edu.utn.frba.ddsi.auth.repositories.jpa;

import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.auth.repositories.UsuarioRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaUsuarioRepository implements UsuarioRepository {

    private final SpringDataUsuarioRepository springDataRepository;

    public JpaUsuarioRepository(SpringDataUsuarioRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Usuario> findByNombreDeUsuario(String nombreDeUsuario) {
        return springDataRepository.findByNombreDeUsuario(nombreDeUsuario);
    }

    @Override
    public boolean existsByNombreDeUsuario(String nombreDeUsuario) {
        return springDataRepository.existsByNombreDeUsuario(nombreDeUsuario);
    }

    @Override
    public boolean existsByEmail(String email) {
        return springDataRepository.existsByEmail(email);
    }

    @Override
    public Optional<Usuario> findByGoogleId(String googleId) {
        return springDataRepository.findByGoogleId(googleId);
    }

    @Override
    public Usuario save(Usuario usuario) {
        return springDataRepository.save(usuario);
    }

    @Override
    public Optional<Usuario> findByPerfil(Rol rol, Long personaId) {
        return springDataRepository.findByPerfil(rol, personaId);
    }

    @Override
    public void delete(Usuario usuario) {
        springDataRepository.delete(usuario);
    }
}
