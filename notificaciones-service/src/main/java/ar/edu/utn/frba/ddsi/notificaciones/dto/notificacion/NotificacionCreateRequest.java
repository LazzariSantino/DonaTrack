package ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion;


public record NotificacionCreateRequest(
        String medio,
        String destinatario,
        String mensaje,
        Long personaId,
        String tipoPersona,
        String motivo
) {}
