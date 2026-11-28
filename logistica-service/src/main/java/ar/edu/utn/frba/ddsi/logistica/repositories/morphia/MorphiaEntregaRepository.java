package ar.edu.utn.frba.ddsi.logistica.repositories.morphia;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.repositories.EntregaRepository;
import dev.morphia.Datastore;
import dev.morphia.query.FindOptions;
import dev.morphia.query.Sort;
import dev.morphia.query.filters.Filters;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MorphiaEntregaRepository implements EntregaRepository {

    private final Datastore datastore;

    public MorphiaEntregaRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public List<Entrega> findAll() {
        return datastore.find(Entrega.class).stream().toList();
    }

    @Override
    public Optional<Entrega> findById(ObjectId id) {
        return Optional.ofNullable(datastore.find(Entrega.class).filter(Filters.eq("_id", id)).first());
    }

    @Override
    public Optional<Entrega> findByDonacionId(Long donacionId) {
        Entrega entrega = datastore.find(Entrega.class)
                .filter(Filters.eq("donacionIds", donacionId))
                .first(new FindOptions().sort(Sort.descending("_id")));
        return Optional.ofNullable(entrega);
    }

    @Override
    public Optional<Entrega> findByTokenDeSeguimiento(String token) {
        return Optional.ofNullable(datastore.find(Entrega.class)
                .filter(Filters.eq("tokenDeSeguimiento", token))
                .first());
    }

    @Override
    public List<Entrega> findByEntidadBeneficiariaId(Long entidadBeneficiariaId) {
        return datastore.find(Entrega.class)
                .filter(Filters.eq("entidadBeneficiariaId", entidadBeneficiariaId))
                .stream()
                .toList();
    }

    @Override
    public Entrega save(Entrega entrega) {
        return datastore.save(entrega);
    }
}
