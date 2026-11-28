package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Frecuencia;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FrecuenciaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaFrecuenciaRepository implements FrecuenciaRepository {
    private final SpringDataFrecuenciaRepository springDataRepository;

    public JpaFrecuenciaRepository(SpringDataFrecuenciaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Frecuencia> findByNombre(String nombre) {
        return springDataRepository.findByNombre(nombre);
    }

    @Override
    public Frecuencia save(Frecuencia frecuencia) {
        return springDataRepository.save(frecuencia);
    }
}
