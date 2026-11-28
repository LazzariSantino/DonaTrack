package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.repositories.RubroRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaRubroRepository implements RubroRepository {
    private final SpringDataRubroRepository springDataRepository;

    public JpaRubroRepository(SpringDataRubroRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Rubro> findByNombre(String nombre) {
        return springDataRepository.findByNombre(nombre);
    }

    @Override
    public Rubro save(Rubro rubro) {
        return springDataRepository.save(rubro);
    }
}
