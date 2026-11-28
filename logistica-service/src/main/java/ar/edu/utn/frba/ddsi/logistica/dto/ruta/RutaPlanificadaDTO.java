package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

// Forma real de "data.routes" del proveedor externo: el camión viaja como truckId String, no como DTO de dominio.
@JsonIgnoreProperties(ignoreUnknown = true)
public record RutaPlanificadaDTO(
        String truckId,
        String assignedRouteId,
        String estimatedStartTime,
        String estimatedEndTime,
        Double totalDistanceKm,
        Double totalDurationMins,
        List<StopPlanificadoDTO> stops
) {
}