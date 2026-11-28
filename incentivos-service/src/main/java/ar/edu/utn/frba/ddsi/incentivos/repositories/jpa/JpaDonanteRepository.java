package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaRacha;
import ar.edu.utn.frba.ddsi.incentivos.repositories.DonanteRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class JpaDonanteRepository implements DonanteRepository {
    private final SpringDataDonanteRepository springDataRepository;

    public JpaDonanteRepository(SpringDataDonanteRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<Donante> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public Optional<Donante> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Optional<Donante> findByIdExterno(Long idExterno) {
        return springDataRepository.findByIdExterno(idExterno);
    }

    @Override
    public Donante save(Donante donante) {
        return springDataRepository.save(donante);
    }

    @Override
    public List<Donante> saveAll(List<Donante> donantes) {
        return springDataRepository.saveAll(donantes);
    }

    @Override
    public void delete(Donante donante) {
        springDataRepository.delete(donante);
    }

    @Override
    public List<Donante> findAllConRacha() {
        return springDataRepository.findAllConEstrategia(new EstrategiaRacha());
    }

    @Override
    public List<Donante> findAllConMisionEnCurso(Mision mision) {
        return springDataRepository.findAllConMisionEnCurso(mision);
    }

    @Override
    public Optional<LocalDateTime> findUltimaFechaDeAlta() {
        return springDataRepository.findUltimaFechaDeAlta();
    }
}
