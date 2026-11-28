package ar.edu.utn.frba.ddsi.auth.repositories.jpa;

import ar.edu.utn.frba.ddsi.auth.models.entities.sesion.SesionDeRefresco;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface SpringDataSesionDeRefrescoRepository extends JpaRepository<SesionDeRefresco, Long> {

    Optional<SesionDeRefresco> findByHashDelToken(String hashDelToken);

    @Modifying
    @Query("update SesionDeRefresco s set s.revocada = :ahora where s.familia = :familia and s.revocada is null")
    void revocarFamilia(@Param("familia") String familia, @Param("ahora") Instant ahora);

    @Modifying
    @Query("delete from SesionDeRefresco s where s.nombreDeUsuario = :nombreDeUsuario and s.vence < :ahora")
    void borrarVencidas(@Param("nombreDeUsuario") String nombreDeUsuario, @Param("ahora") Instant ahora);
}
