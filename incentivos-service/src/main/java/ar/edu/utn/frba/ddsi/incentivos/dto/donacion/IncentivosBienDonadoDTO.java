package ar.edu.utn.frba.ddsi.incentivos.dto.donacion;

public record IncentivosBienDonadoDTO(
        Long categoriaId,
        Long subcategoriaId,
        Double cantidad,
        String unidad
) {
}
