package ar.edu.utn.frba.ddsi.incentivos.dto.catalogo;

public record MisionDelCatalogoResponse(
        Long id,
        String nombre,
        String descripcion,
        int objetivo,
        String estrategia,
        boolean activa,
        Long insigniaId,
        String insignia,
        String imagenInsignia) {
}
