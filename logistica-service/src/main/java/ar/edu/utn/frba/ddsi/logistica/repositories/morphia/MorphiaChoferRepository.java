package ar.edu.utn.frba.ddsi.logistica.repositories.morphia;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Chofer;
import ar.edu.utn.frba.ddsi.logistica.repositories.ChoferRepository;
import dev.morphia.Datastore;
import dev.morphia.query.FindOptions;
import dev.morphia.query.Sort;
import dev.morphia.query.filters.Filters;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MorphiaChoferRepository implements ChoferRepository {
    private static final long PRIMER_LEGAJO = 1000L;

    private final Datastore datastore;

    public MorphiaChoferRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public List<Chofer> findAll() {
        return datastore.find(Chofer.class).iterator(new FindOptions().sort(Sort.ascending("legajo"))).toList();
    }

    @Override
    public Optional<Chofer> findById(ObjectId id) {
        return Optional.ofNullable(datastore.find(Chofer.class).filter(Filters.eq("_id", id)).first());
    }

    @Override
    public Optional<Chofer> findByLegajo(Long legajo) {
        return Optional.ofNullable(datastore.find(Chofer.class).filter(Filters.eq("legajo", legajo)).first());
    }

    @Override
    public List<Chofer> findByCamion(ObjectId camionId) {
        return datastore.find(Chofer.class).filter(Filters.eq("camionAsignado", camionId)).iterator().toList();
    }

    @Override
    public boolean existsByLegajo(Long legajo) {
        return this.findByLegajo(legajo).isPresent();
    }

    @Override
    public Long proximoLegajo() {
        Chofer ultimo = datastore.find(Chofer.class).first(new FindOptions().sort(Sort.descending("legajo")));
        return ultimo == null ? PRIMER_LEGAJO : ultimo.getLegajo() + 1;
    }

    @Override
    public Chofer save(Chofer chofer) {
        return datastore.save(chofer);
    }

    @Override
    public void delete(Chofer chofer) {
        if (chofer.getId() == null) {
            return;
        }
        datastore.delete(chofer);
    }
}
