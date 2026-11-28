package ar.edu.utn.frba.ddsi.incentivos.dto.catalogo;

public record InsigniaDelCatalogoResponse(
        Long id,
        String nombre,
        String descripcion,
        String imagen,
        Long misionId,
        String mision,
        boolean misionActiva,
        boolean ganada) {
}
