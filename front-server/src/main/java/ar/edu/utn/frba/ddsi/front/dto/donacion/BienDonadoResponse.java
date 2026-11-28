package ar.edu.utn.frba.ddsi.front.dto.donacion;

public record BienDonadoResponse(
        Double cantidad,
        String unidad,
        String descripcion,
        String foto) {

    public String resumen() {
        if (cantidad == null) {
            return descripcion;
        }
        long entera = Math.round(cantidad);
        return entera + " " + (unidad == null ? "" : unidad.toLowerCase() + " de ") + descripcion;
    }
}
