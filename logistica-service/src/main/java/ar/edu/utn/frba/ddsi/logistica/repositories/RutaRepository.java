package ar.edu.utn.frba.ddsi.logistica.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface RutaRepository {

    List<Ruta> findAll();

    Optional<Ruta> findById(ObjectId id);

    Optional<Ruta> findByEntregaPendiente(ObjectId entregaId);

    boolean existsEnCursoDeCamion(ObjectId camionId);

    Optional<Ruta> findActivaDeCamion(ObjectId camionId);
    List<Ruta> findDeCamion(ObjectId camionId);

    Ruta save(Ruta ruta);

    void delete(Ruta ruta);
}
