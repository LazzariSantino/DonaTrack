package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

public record SubcategoriaResponse(
        Long id,
        String nombre,
        Long categoriaId,
        String categoriaNombre,
        String condicion) {
}