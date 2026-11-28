package ar.edu.utn.frba.ddsi.common.mensajeria;

public enum ColaDeEventos {
    NOTIFICACIONES_DONACION_ASIGNADA("notificaciones.donacion-asignada.queue", "donacion.asignada"),
    NOTIFICACIONES_DONANTE_INACTIVO("notificaciones.donante-inactivo.queue", "donante.inactivo"),
    NOTIFICACIONES_DONANTE_IMPORTADO("notificaciones.donante-importado.queue", "donante.importado"),
    NOTIFICACIONES_CARGA_REGISTRADA("notificaciones.carga-registrada.queue", "donacion.carga-registrada"),
    NOTIFICACIONES_MISION_COMPLETADA("notificaciones.mision-completada.queue", "incentivos.mision-completada"),
    NOTIFICACIONES_CAMBIO_CATEGORIA("notificaciones.cambio-categoria.queue", "incentivos.cambio-categoria"),
    NOTIFICACIONES_RUTA_INICIADA("notificaciones.ruta-iniciada.queue", "ruta.iniciada"),
    NOTIFICACIONES_ENTREGA_EXITOSA("notificaciones.entrega-exitosa.queue", "entrega.exitosa"),
    NOTIFICACIONES_ENTREGA_FALLIDA("notificaciones.entrega-fallida.queue", "entrega.fallida"),

    INCENTIVOS_DONANTE_REGISTRADO("incentivos.donante-registrado", "donante.registrado"),
    INCENTIVOS_DONANTE_DADO_DE_BAJA("incentivos.donante-dado-de-baja", "donante.dado-de-baja"),
    INCENTIVOS_CARGA_REGISTRADA("incentivos.carga-registrada", "donacion.carga-registrada"),
    INCENTIVOS_DONACION_RECIBIDA("incentivos.donacion-recibida", "donacion.recibida"),

    DONACIONES_IMPORTACION_PEDIDA("donaciones.importacion-pedida", "donantes.importacion-pedida"),
    DONACIONES_ENTREGA_PLANIFICADA("donaciones.entrega-planificada", "entrega.planificada"),
    DONACIONES_RUTA_INICIADA("donaciones.ruta-iniciada", "ruta.iniciada"),
    DONACIONES_ENTREGA_EXITOSA("donaciones.entrega-exitosa", "entrega.exitosa"),
    DONACIONES_ENTREGA_FALLIDA("donaciones.entrega-fallida", "entrega.fallida"),
    DONACIONES_ENTREGA_DEVUELTA("donaciones.entrega-devuelta", "entrega.devuelta-a-deposito"),
    DONACIONES_ENTREGA_CANCELADA("donaciones.entrega-cancelada", "entrega.cancelada"),

    LOGISTICA_CAMION_UBICACION("logistica.camion-ubicacion.queue", "camion.ubicacion");

    public static final String EXCHANGE = "donatrack.events";
    public static final String EXCHANGE_DE_DESCARTE = "donatrack.events.dlx";
    public static final String SUFIJO_DE_DESCARTE = ".dlq";

    private final String nombre;
    private final String routingKey;

    ColaDeEventos(String nombre, String routingKey) {
        this.nombre = nombre;
        this.routingKey = routingKey;
    }

    public String nombre() {
        return nombre;
    }

    public String routingKey() {
        return routingKey;
    }

    public String colaDeDescarte() {
        return nombre + SUFIJO_DE_DESCARTE;
    }
}
