package ar.edu.utn.frba.ddsi.logistica.dto.externo;

import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionErrorDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Lo que devuelve GET /plan-route/{id}: el mismo resultado que trae el webhook, pero
// consultado. "result" sólo viene si terminó bien; "error", si falló.
@JsonIgnoreProperties(ignoreUnknown = true)
public record EstadoPlanificacionExternaResponse(
        String requestId,
        String status,
        String createdAt,
        String updatedAt,
        RutaPlanificacionCallbackRequest.CallbackData result,
        RutaPlanificacionErrorDTO error
) {
    // PENDING y PROCESSING todavía no terminaron: se vuelve a preguntar en la próxima vuelta.
    public boolean termino() {
        return "COMPLETED".equals(status) || "FAILED".equals(status);
    }

    public RutaPlanificacionCallbackRequest comoCallback() {
        return "COMPLETED".equals(status)
                ? RutaPlanificacionCallbackRequest.completado(requestId, updatedAt, result)
                : RutaPlanificacionCallbackRequest.fallido(requestId, updatedAt, error);
    }
}
