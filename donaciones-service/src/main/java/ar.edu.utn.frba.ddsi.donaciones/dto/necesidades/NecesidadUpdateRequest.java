package ar.edu.utn.frba.ddsi.donaciones.dto.necesidades;

public record NecesidadUpdateRequest(
        Long id,
        Long subcategoriaId,
        String descripcion,
        String motivo,
        double cantidadRequerida,
        String unidad,
        String tipoNecesidad,
        String frecuenciaNombre,
        Integer frecuenciaDias,
        Long entidadBeneficiariaId) {
}
