package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.EstadoSolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.repositories.SolicitudPlanificacionRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

// Lo mínimo del repositorio de Mongo: guardar, buscar y los filtros que usa el servicio.
class SolicitudesEnMemoria implements SolicitudPlanificacionRepository {
    private final Map<String, SolicitudPlanificacion> porId = new LinkedHashMap<>();

    @Override
    public SolicitudPlanificacion save(SolicitudPlanificacion solicitud) {
        porId.put(solicitud.getRequestId(), solicitud);
        return solicitud;
    }

    @Override
    public Optional<SolicitudPlanificacion> findByRequestId(String requestId) {
        return Optional.ofNullable(porId.get(requestId));
    }

    @Override
    public List<SolicitudPlanificacion> findAll() {
        return new ArrayList<>(porId.values());
    }

    @Override
    public List<SolicitudPlanificacion> findPendientes() {
        return porId.values().stream().filter(SolicitudPlanificacion::estaPendiente).toList();
    }

    @Override
    public List<SolicitudPlanificacion> findEsperandoReplanificacion() {
        return porId.values().stream().filter(SolicitudPlanificacion::esperaReplanificacion).toList();
    }

    @Override
    public Optional<LocalDate> ultimaJornadaPlanificada() {
        return porId.values().stream()
                .filter(solicitud -> solicitud.getEstado() != EstadoSolicitudPlanificacion.FALLIDA)
                .map(SolicitudPlanificacion::getFechaPlanificada)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder());
    }

    @Override
    public void deleteByRequestId(String requestId) {
        porId.remove(requestId);
    }
}
