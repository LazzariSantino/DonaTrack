package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.List;

// Forma real del webhook del proveedor externo: "routing.completed" trae "data", "routing.failed" trae "error".
@JsonIgnoreProperties(ignoreUnknown = true)
public record RutaPlanificacionCallbackRequest(
        @JsonProperty("event_id") String eventId,
        @JsonProperty("event_type") String eventType,
        @JsonProperty("request_id") String requestId,
        String timestamp,
        CallbackData data,
        RutaPlanificacionErrorDTO error
) {
    private static final String COMPLETADO = "routing.completed";
    private static final String FALLIDO = "routing.failed";

    // El resultado puede llegar por el webhook o por la consulta del estado: los dos se
    // arman con esta misma forma para terminar en el mismo lugar.
    public static RutaPlanificacionCallbackRequest completado(String requestId, String cuando, CallbackData data) {
        return new RutaPlanificacionCallbackRequest(null, COMPLETADO, requestId, cuando, data, null);
    }

    public static RutaPlanificacionCallbackRequest fallido(String requestId, String cuando, RutaPlanificacionErrorDTO error) {
        return new RutaPlanificacionCallbackRequest(null, FALLIDO, requestId, cuando, null, error);
    }

    public boolean fueExitoso() {
        return COMPLETADO.equals(eventType);
    }

    public List<RutaPlanificadaDTO> rutas() {
        return (data != null && data.routes() != null) ? data.routes() : Collections.emptyList();
    }

    public List<EntregaNoAsignadaDTO> entregasNoAsignadas() {
        return (data != null && data.unassignedDeliveries() != null) ? data.unassignedDeliveries() : Collections.emptyList();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CallbackData(
            List<RutaPlanificadaDTO> routes,
            List<EntregaNoAsignadaDTO> unassignedDeliveries
    ) {}
}