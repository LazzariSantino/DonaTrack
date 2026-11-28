package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion;

public enum MotivoNotificacion {
    LOTE_RECIBIDO("Donación recibida"),
    DONACION_ASIGNADA("Donación asignada"),
    RUTA_INICIADA("Una entrega está en camino"),
    ENTREGA_EXITOSA("Entrega confirmada"),
    ENTREGA_FALLIDA("Entrega no realizada"),
    MISION_COMPLETADA("Misión cumplida"),
    CAMBIO_CATEGORIA("Cambio de rango"),
    DONANTE_INACTIVO("Te extrañamos"),
    INVITACION("Activá tu cuenta"),
    CANAL_DE_ENVIO("Estado de un canal de envío"),
    GENERAL("Novedades");

    private final String etiqueta;

    MotivoNotificacion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String asunto() {
        return this.etiqueta + " — DonaTrack";
    }

    public static boolean esValido(String motivo) {
        if (motivo == null) {
            return false;
        }
        try {
            MotivoNotificacion.valueOf(motivo.trim().toUpperCase());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static MotivoNotificacion desde(String motivo) {
        return motivo == null ? GENERAL : MotivoNotificacion.valueOf(motivo.trim().toUpperCase());
    }
}
