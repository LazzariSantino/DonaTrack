package ar.edu.utn.frba.ddsi.auth.repositories.jpa;

import ar.edu.utn.frba.ddsi.auth.models.entities.sesion.SesionDeRefresco;
import ar.edu.utn.frba.ddsi.auth.repositories.SesionDeRefrescoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public class JpaSesionDeRefrescoRepository implements SesionDeRefrescoRepository {

    private final SpringDataSesionDeRefrescoRepository springDataRepository;

    public JpaSesionDeRefrescoRepository(SpringDataSesionDeRefrescoRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<SesionDeRefresco> findByHashDelToken(String hashDelToken) {
        return springDataRepository.findByHashDelToken(hashDelToken);
    }

    @Override
    public SesionDeRefresco save(SesionDeRefresco sesion) {
        return springDataRepository.save(sesion);
    }

    @Override
    public void revocarFamilia(String familia, Instant ahora) {
        springDataRepository.revocarFamilia(familia, ahora);
    }

    @Override
    public void borrarVencidas(String nombreDeUsuario, Instant ahora) {
        springDataRepository.borrarVencidas(nombreDeUsuario, ahora);
    }
}
