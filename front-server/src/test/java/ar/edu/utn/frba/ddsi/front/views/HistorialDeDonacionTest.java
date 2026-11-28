package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.HistorialEstadoResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistorialDeDonacionTest {

    @Test
    void laFechaDeAsignacionEsLaDeLaUltimaVezQueSeAsigno() {
        HistorialDeDonacion historial = new HistorialDeDonacion(List.of(
                paso("EN_DEPOSITO", 1),
                paso("ASIGNACION_REALIZADA", 2),
                paso("ENTREGA_FALLIDA", 5),
                paso("EN_DEPOSITO", 6),
                paso("ASIGNACION_REALIZADA", 8)));
        assertEquals("08/10/2026", historial.fechaDeAsignacion());
    }

    @Test
    void sinAsignacionNoHayFecha() {
        assertEquals("—", new HistorialDeDonacion(List.of(paso("EN_DEPOSITO", 1))).fechaDeAsignacion());
    }

    @Test
    void unaDonacionSinHistorialNoArruinaLasDemas() {
        List<DonacionResponse> donaciones = List.of(donacion(1L), donacion(2L));
        Map<Long, HistorialDeDonacion> historiales = HistorialDeDonacion.de(donaciones, id -> {
            if (id == 1L) {
                throw new IllegalStateException("donaciones-service no contesta");
            }
            return List.of(paso("EN_DEPOSITO", 1));
        });
        assertTrue(historiales.get(1L).estaVacio());
        assertEquals(1, historiales.get(2L).pasos().size());
    }

    private static HistorialEstadoResponse paso(String estado, int dia) {
        return new HistorialEstadoResponse(estado, LocalDateTime.of(2026, 10, dia, 10, 0), null, null, null);
    }

    private static DonacionResponse donacion(Long id) {
        return new DonacionResponse(id, 1L, "Juan Pérez", null, "Arroz", "Alimentos", null, List.of(),
                null, null, "EN_DEPOSITO", null, null, null, null);
    }
}
