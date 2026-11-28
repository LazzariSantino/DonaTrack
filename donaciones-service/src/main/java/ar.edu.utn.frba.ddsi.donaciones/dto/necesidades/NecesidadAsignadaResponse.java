package ar.edu.utn.frba.ddsi.donaciones.dto.necesidades;

import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.AsignacionResponse;

import java.util.List;

public record NecesidadAsignadaResponse(
        Long idNecesidad,
        Long subcategoriaId,
        String descripcion,
        List<AsignacionResponse> asignaciones,
        double cantidadRequerida,
        double cantidadEnCamino,
        double cantidadPorAsignar,
        String razonSocialEntidadNecesitada) {
}
