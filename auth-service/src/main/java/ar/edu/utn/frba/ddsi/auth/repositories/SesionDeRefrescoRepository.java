package ar.edu.utn.frba.ddsi.auth.repositories;

import ar.edu.utn.frba.ddsi.auth.models.entities.sesion.SesionDeRefresco;

import java.time.Instant;
import java.util.Optional;

public interface SesionDeRefrescoRepository {
    Optional<SesionDeRefresco> findByHashDelToken(String hashDelToken);
    SesionDeRefresco save(SesionDeRefresco sesion);
    void revocarFamilia(String familia, Instant ahora);
    void borrarVencidas(String nombreDeUsuario, Instant ahora);
}
