package ar.edu.utn.frba.ddsi.logistica.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface CamionRepository {

    List<Camion> findAll();

    Optional<Camion> findById(ObjectId id);

    Camion save(Camion camion);

    void delete(Camion camion);

    boolean existsByPatente(String patente);

    Optional<Camion> findByPatente(String patente);
}