package ar.edu.utn.frba.ddsi.donaciones.dto.incentivos;

public record IncentivosBienDonadoDTO(
        Long categoriaId,
        Long subcategoriaId,
        Double cantidad,
        String unidad
) {}
