package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoAsignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoSubatendidos;
import ar.edu.utn.frba.ddsi.donaciones.repositories.AlgoritmoAsignacionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaAlgoritmoAsignacionRepository implements AlgoritmoAsignacionRepository {
    private final SpringDataAlgoritmoAsignacionRepository springDataRepository;

    public JpaAlgoritmoAsignacionRepository(SpringDataAlgoritmoAsignacionRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<AlgoritmoAsignacion> findAll() {
        return springDataRepository.findAllOrdenados();
    }

    @Override
    public Optional<AlgoritmoCompatibilidadSemantica> findCompatibilidadSemantica() {
        return springDataRepository.findCompatibilidadSemantica();
    }

    @Override
    public Optional<AlgoritmoSubatendidos> findSubatendidos() {
        return springDataRepository.findSubatendidos();
    }
}
