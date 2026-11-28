package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.repositories.InsigniaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaInsigniaRepository implements InsigniaRepository {
    private final SpringDataInsigniaRepository springDataRepository;

    public JpaInsigniaRepository(SpringDataInsigniaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<Insignia> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public Optional<Insignia> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Insignia save(Insignia insignia) {
        return springDataRepository.save(insignia);
    }

    @Override
    public void delete(Insignia insignia) {
        springDataRepository.delete(insignia);
    }

    @Override
    public boolean fueGanada(Insignia insignia) {
        return springDataRepository.fueGanada(insignia);
    }
}
