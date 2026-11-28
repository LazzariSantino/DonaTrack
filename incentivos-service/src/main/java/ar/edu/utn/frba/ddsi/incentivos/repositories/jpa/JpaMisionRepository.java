package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.repositories.MisionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaMisionRepository implements MisionRepository {
    private final SpringDataMisionRepository springDataRepository;

    public JpaMisionRepository(SpringDataMisionRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<Mision> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public Optional<Mision> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Mision save(Mision mision) {
        return springDataRepository.save(mision);
    }

    @Override
    public void delete(Mision mision) {
        springDataRepository.delete(mision);
    }
}
