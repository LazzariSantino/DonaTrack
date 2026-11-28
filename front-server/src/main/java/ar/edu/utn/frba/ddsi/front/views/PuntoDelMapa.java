package ar.edu.utn.frba.ddsi.front.views;

public record PuntoDelMapa(
        String id,
        String tipo,
        double latitud,
        double longitud,
        String titulo,
        String detalle,
        String href) {

    public static final String ENTIDAD = "entidad";
    public static final String CAMION = "camion";
    public static final String DESTINO = "destino";
}
