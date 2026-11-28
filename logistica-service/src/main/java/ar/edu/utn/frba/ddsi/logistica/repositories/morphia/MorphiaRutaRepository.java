package ar.edu.utn.frba.ddsi.logistica.repositories.morphia;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import dev.morphia.Datastore;
import dev.morphia.query.FindOptions;
import dev.morphia.query.Sort;
import dev.morphia.query.filters.Filters;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MorphiaRutaRepository implements RutaRepository {

    private final Datastore datastore;

    public MorphiaRutaRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public List<Ruta> findAll() {
        return datastore.find(Ruta.class).stream().toList();
    }

    @Override
    public Optional<Ruta> findById(ObjectId id) {
        return Optional.ofNullable(datastore.find(Ruta.class).filter(Filters.eq("_id", id)).first());
    }

    @Override
    public Optional<Ruta> findByEntregaPendiente(ObjectId entregaId) {
        return Optional.ofNullable(datastore.find(Ruta.class)
                .filter(Filters.eq("destinosPendientes.entregaId", entregaId))
                .first());
    }

    @Override
    public boolean existsEnCursoDeCamion(ObjectId camionId) {
        return datastore.find(Ruta.class)
                .filter(Filters.eq("camionId", camionId), Filters.eq("estado", EstadoRuta.EN_CURSO))
                .count() > 0;
    }

    @Override
    public List<Ruta> findDeCamion(ObjectId camionId) {
        return datastore.find(Ruta.class)
                .filter(Filters.eq("camionId", camionId))
                .iterator(new FindOptions().sort(Sort.descending("fecha"), Sort.descending("_id")))
                .toList();
    }

    @Override
    public Optional<Ruta> findActivaDeCamion(ObjectId camionId) {
        Ruta enCurso = datastore.find(Ruta.class)
                .filter(Filters.eq("camionId", camionId), Filters.eq("estado", EstadoRuta.EN_CURSO))
                .first();
        if (enCurso != null) {
            return Optional.of(enCurso);
        }
        return Optional.ofNullable(datastore.find(Ruta.class)
                .filter(Filters.eq("camionId", camionId), Filters.eq("estado", EstadoRuta.PLANIFICADA))
                .first(new FindOptions().sort(Sort.ascending("_id"))));
    }

    @Override
    public Ruta save(Ruta ruta) {
        return datastore.save(ruta);
    }

    @Override
    public void delete(Ruta ruta) {
        datastore.delete(ruta);
    }
}
