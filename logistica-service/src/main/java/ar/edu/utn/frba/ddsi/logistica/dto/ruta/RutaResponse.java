package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import java.time.LocalDate;
import java.util.List;

public record RutaResponse(
        String id,
        String camionId,
        LocalDate fecha,
        String estado,
        List<DestinoResponse> destinosPendientes,
        List<DestinoResponse> destinosEntregados,
        List<DestinoResponse> destinosFallidos
) {
}