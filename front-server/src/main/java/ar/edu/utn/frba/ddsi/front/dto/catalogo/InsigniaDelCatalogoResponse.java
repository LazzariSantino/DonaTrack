package ar.edu.utn.frba.ddsi.front.dto.catalogo;

public record InsigniaDelCatalogoResponse(
        Long id,
        String nombre,
        String descripcion,
        String imagen,
        Long misionId,
        String mision,
        boolean misionActiva,
        boolean ganada) {

    public boolean tieneImagen() {
        return imagen != null && !imagen.isBlank();
    }

    public boolean sePuedeBorrar() {
        return misionId == null && !ganada;
    }
}
