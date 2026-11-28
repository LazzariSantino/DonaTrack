package ar.edu.utn.frba.ddsi.logistica.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SolicitudPlanificacionRepository {

    SolicitudPlanificacion save(SolicitudPlanificacion solicitud);

    Optional<SolicitudPlanificacion> findByRequestId(String requestId);

    List<SolicitudPlanificacion> findAll();

    List<SolicitudPlanificacion> findPendientes();

    List<SolicitudPlanificacion> findEsperandoReplanificacion();

    Optional<LocalDate> ultimaJornadaPlanificada();

    void deleteByRequestId(String requestId);
}
