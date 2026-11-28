package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;

import java.util.List;
import java.util.Optional;

public interface MisionRepository {
    List<Mision> findAll();

    Optional<Mision> findById(Long id);

    Mision save(Mision mision);

    void delete(Mision mision);
}
