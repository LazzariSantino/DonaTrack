package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.externo.CallbackUrlRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.RegistroGrupoResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;

import java.util.List;

public interface PlanificacionRutasService {

    void planificarRutasDelDia();

    void planificarAhora();

    List<SolicitudPlanificacion> listarSolicitudes();

    void consultarSolicitudesAbiertas();

    void replanificarNoAsignadas();

    RegistroGrupoResponse registrarGrupo(RegistroGrupoRequest registro);

    CallbackUrlRequest cambiarCallback(String callbackUrl);
}