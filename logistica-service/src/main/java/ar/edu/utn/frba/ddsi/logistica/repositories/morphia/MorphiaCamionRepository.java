package ar.edu.utn.frba.ddsi.logistica.repositories.morphia;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import dev.morphia.Datastore;
import dev.morphia.query.filters.Filters;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MorphiaCamionRepository implements CamionRepository {

    private final Datastore datastore;

    public MorphiaCamionRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public List<Camion> findAll() {
        return datastore.find(Camion.class).stream().toList();
    }

    @Override
    public Optional<Camion> findById(ObjectId id) {
        return Optional.ofNullable(datastore.find(Camion.class).filter(Filters.eq("_id", id)).first());
    }

    @Override
    public Camion save(Camion camion) {
        return datastore.save(camion);
    }

    @Override
    public void delete(Camion camion) {
        if (camion.getIdCamion() == null) {
            return;
        }
        datastore.delete(camion);
    }

    @Override
    public boolean existsByPatente(String patente) {
        return datastore.find(Camion.class).filter(Filters.eq("patente", patente)).first() != null;
    }

    @Override
    public Optional<Camion> findByPatente(String patente) {
        return Optional.ofNullable(datastore.find(Camion.class).filter(Filters.eq("patente", patente)).first());
    }
}
