package ar.edu.utn.frba.ddsi.auth.repositories.jpa;

import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataUsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNombreDeUsuario(String nombreDeUsuario);

    boolean existsByNombreDeUsuario(String nombreDeUsuario);

    boolean existsByEmail(String email);

    Optional<Usuario> findByGoogleId(String googleId);

    @Query("select u from Usuario u join u.perfiles p where p.rol = :rol and p.personaId = :personaId")
    Optional<Usuario> findByPerfil(@Param("rol") Rol rol, @Param("personaId") Long personaId);
}
