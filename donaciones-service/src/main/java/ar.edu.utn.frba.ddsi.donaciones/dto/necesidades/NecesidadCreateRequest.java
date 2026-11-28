package ar.edu.utn.frba.ddsi.donaciones.dto.necesidades;

public record NecesidadCreateRequest(
        String descripcion,
        String motivo,
        Long subcategoriaId,
        double cantidadRequerida,
        String unidad,
        String tipoNecesidad,
        String frecuenciaNombre,
        Integer frecuenciaDias,
        Long entidadBeneficiariaId) {
}
