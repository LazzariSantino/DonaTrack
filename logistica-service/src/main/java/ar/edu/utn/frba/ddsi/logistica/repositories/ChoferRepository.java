package ar.edu.utn.frba.ddsi.logistica.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Chofer;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface ChoferRepository {
    List<Chofer> findAll();
    Optional<Chofer> findById(ObjectId id);
    Optional<Chofer> findByLegajo(Long legajo);
    List<Chofer> findByCamion(ObjectId camionId);
    boolean existsByLegajo(Long legajo);
    Long proximoLegajo();
    Chofer save(Chofer chofer);
    void delete(Chofer chofer);
}
