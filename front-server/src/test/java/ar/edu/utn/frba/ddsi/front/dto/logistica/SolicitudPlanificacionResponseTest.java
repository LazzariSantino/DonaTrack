package ar.edu.utn.frba.ddsi.front.dto.logistica;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SolicitudPlanificacionResponseTest {

    @Test
    void siLaUltimaSalioBienNoQuedaNadaSinTerminar() {
        List<SolicitudPlanificacionResponse> solicitudes = List.of(
                solicitud("a", 1, "FALLIDA"),
                solicitud("b", 2, "COMPLETADA"));
        assertEquals(List.of(), SolicitudPlanificacionResponse.sinTerminar(solicitudes));
    }

    @Test
    void lasPosterioresALaUltimaCompletadaSeMuestranDeLaMasNueva() {
        List<SolicitudPlanificacionResponse> solicitudes = List.of(
                solicitud("a", 1, "COMPLETADA"),
                solicitud("b", 2, "FALLIDA"),
                solicitud("c", 3, "PENDIENTE"));
        assertEquals(List.of("c", "b"), SolicitudPlanificacionResponse.sinTerminar(solicitudes).stream()
                .map(SolicitudPlanificacionResponse::requestId).toList());
    }

    @Test
    void sinNingunaCompletadaSeMuestranTodas() {
        List<SolicitudPlanificacionResponse> solicitudes = List.of(solicitud("a", 1, "PENDIENTE"));
        assertEquals(1, SolicitudPlanificacionResponse.sinTerminar(solicitudes).size());
    }

    private static SolicitudPlanificacionResponse solicitud(String id, int hora, String estado) {
        return new SolicitudPlanificacionResponse(id, LocalDateTime.of(2026, 10, 10, hora, 0), estado,
                "FALLIDA".equals(estado) ? "El proveedor no contestó" : null, null, List.of());
    }
}
