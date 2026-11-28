package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResultadoDeLaRecepcionTest {

    @Test
    void cuentaEnCuantasDonacionesSeDividioElLoteYPorQue() {
        String aviso = ResultadoDeLaRecepcion.aviso(List.of(
                donacion("Sillas", "USADO", null, 6, 4),
                donacion("Fideos secos", null, LocalDate.of(2027, 7, 1), 100)));

        assertEquals("El lote se dividió en 2 donaciones en depósito: Sillas, usado (10 unidades); "
                + "Fideos secos, vence el 01/07/2027 (100 unidades).", aviso);
    }

    @Test
    void conUnSoloBienHablaDeUnaDonacion() {
        assertEquals("Quedó 1 donación en depósito: Mesas, nuevo (1 unidades).",
                ResultadoDeLaRecepcion.aviso(List.of(donacion("Mesas", "NUEVO", null, 1))));
    }

    private static DonacionResponse donacion(String subcategoria, String estado, LocalDate vence, double... cantidades) {
        List<BienDonadoResponse> bienes = java.util.Arrays.stream(cantidades)
                .mapToObj(c -> new BienDonadoResponse(c, "UNIDADES", subcategoria, null)).toList();
        return new DonacionResponse(1L, 1L, "Ana", 1L, subcategoria, "Muebles", subcategoria, bienes, vence, estado,
                "EN_DEPOSITO", null, null, null, null);
    }
}
