package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.EstadoSolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.RegistroEstadoSolicitudPlanificacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SolicitudPlanificacionResponse(
        String requestId,
        LocalDateTime fechaCreacion,
        EstadoSolicitudPlanificacion estado,
        String motivoFallo,
        LocalDate fechaPlanificada,
        List<String> codigosNoAsignados,
        List<RegistroEstadoSolicitudPlanificacion> historialEstados
) {
}
