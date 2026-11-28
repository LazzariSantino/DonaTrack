package ar.edu.utn.frba.ddsi.notificaciones.mappers;

import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.EstadoNotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.EstadoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class NotificacionMapper {

    public NotificacionResponse toResponse(Notificacion notificacion) {
        if (notificacion == null) return null;

        EstadoNotificacionResponse estadoActualMapped =
                notificacion.getEstadoActual() != null ? toEstadoResponse(notificacion.getEstadoActual()) : null;

        List<EstadoNotificacionResponse> historialMapped = new ArrayList<>();
        if (notificacion.getHistorialNotificaciones() != null) {
            historialMapped = notificacion.getHistorialNotificaciones().stream()
                    .map(this::toEstadoResponse)
                    .toList();
        }

        return new NotificacionResponse(
                notificacion.getId(),
                notificacion.getMedio(),
                notificacion.getDestinatario(),
                notificacion.getMensaje(),
                this.motivoDe(notificacion),
                notificacion.getPersonaId(),
                notificacion.getTipoPersona(),
                notificacion.estaLeida(),
                notificacion.getFechaDeCreacion(),
                estadoActualMapped,
                historialMapped
        );
    }

    public ResumenNotificacionesResponse toResumen(long noLeidas, List<Notificacion> ultimas) {
        return new ResumenNotificacionesResponse(noLeidas, ultimas.stream().map(this::toResponse).toList());
    }

    private String motivoDe(Notificacion notificacion) {
        MotivoNotificacion motivo = notificacion.getMotivo();
        return (motivo != null ? motivo : MotivoNotificacion.GENERAL).name();
    }

    private EstadoNotificacionResponse toEstadoResponse(EstadoNotificacion estado) {
        if (estado == null) return null;
        return new EstadoNotificacionResponse(
                estado.getId(),
                estado.getTipo() != null ? estado.getTipo().name() : null,
                estado.getHoraDeEstado(),
                estado.getDetalle()
        );
    }
}