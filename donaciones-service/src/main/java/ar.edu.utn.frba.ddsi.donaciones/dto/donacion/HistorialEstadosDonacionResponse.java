package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;

import java.time.LocalDateTime;

public record HistorialEstadosDonacionResponse(
        EstadoDonacion estado,
        LocalDateTime fecha,
        String motivo,
        String responsable,
        String rolDelResponsable) {

    public HistorialEstadosDonacionResponse sinUsuario() {
        return new HistorialEstadosDonacionResponse(estado, fecha, motivo, null, rolDelResponsable);
    }
}
