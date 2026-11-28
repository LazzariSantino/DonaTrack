package ar.edu.utn.frba.ddsi.donaciones.dto.necesidades;

import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.AsignacionResponse;

import java.time.LocalDateTime;
import java.util.List;

// cantidadAsignada (recibido + en camino), cantidadRecibida, cantidadPendiente, porcentajeCobertura
// y estado son los del período vigente: para una recurrente, desde inicioPeriodo hasta
// proximaRenovacion. cantidadEnCamino es lo asignado que todavía no llegó, y
// cantidadRecibidaPeriodoAnterior sólo viene en una recurrente que ya tuvo un período completo.
public record NecesidadResponse(
        Long id,
        String descripcion,
        String motivo,
        Long subcategoria,
        String subcategoriaNombre,
        String categoriaNombre,
        List<AsignacionResponse> asignaciones,
        double cantidadRequerida,
        String unidad,
        double cantidadAsignada,
        double cantidadRecibida,
        double cantidadEnCamino,
        double cantidadPendiente,
        double cantidadPorAsignar,
        int porcentajeCobertura,
        String estado,
        String tipoNecesidad,
        String frecuencia,
        Integer frecuenciaDias,
        LocalDateTime fechaInicio,
        LocalDateTime inicioPeriodo,
        LocalDateTime proximaRenovacion,
        Double cantidadRecibidaPeriodoAnterior,
        Long entidadNecesitadaId,
        String razonSocialEntidadNecesitada,
        boolean pasada,
        boolean cerrada,
        LocalDateTime fechaCierre,
        List<PeriodoResponse> periodosAnteriores) {
}
