package ar.edu.utn.frba.ddsi.logistica.repositories.morphia;

import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.EstadoSolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.repositories.SolicitudPlanificacionRepository;
import dev.morphia.Datastore;
import dev.morphia.query.filters.Filters;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class MorphiaSolicitudPlanificacionRepository implements SolicitudPlanificacionRepository {

    private final Datastore datastore;

    public MorphiaSolicitudPlanificacionRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public SolicitudPlanificacion save(SolicitudPlanificacion solicitud) {
        return datastore.save(solicitud);
    }

    @Override
    public Optional<SolicitudPlanificacion> findByRequestId(String requestId) {
        return Optional.ofNullable(
                datastore.find(SolicitudPlanificacion.class).filter(Filters.eq("_id", requestId)).first());
    }

    @Override
    public List<SolicitudPlanificacion> findAll() {
        return datastore.find(SolicitudPlanificacion.class).stream().toList();
    }

    @Override
    public List<SolicitudPlanificacion> findPendientes() {
        return datastore.find(SolicitudPlanificacion.class)
                .filter(Filters.eq("estado", EstadoSolicitudPlanificacion.PENDIENTE))
                .stream()
                .toList();
    }

    @Override
    public List<SolicitudPlanificacion> findEsperandoReplanificacion() {
        return datastore.find(SolicitudPlanificacion.class)
                .filter(Filters.eq("noAsignadasReplanificadas", false))
                .stream()
                .filter(SolicitudPlanificacion::esperaReplanificacion)
                .toList();
    }

    // La jornada de la última solicitud viva: a partir de ahí hay camiones sin comprometer.
    @Override
    public Optional<LocalDate> ultimaJornadaPlanificada() {
        return datastore.find(SolicitudPlanificacion.class)
                .filter(Filters.ne("estado", EstadoSolicitudPlanificacion.FALLIDA))
                .stream()
                .map(SolicitudPlanificacion::getFechaPlanificada)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder());
    }

    @Override
    public void deleteByRequestId(String requestId) {
        datastore.find(SolicitudPlanificacion.class).filter(Filters.eq("_id", requestId)).delete();
    }
}
