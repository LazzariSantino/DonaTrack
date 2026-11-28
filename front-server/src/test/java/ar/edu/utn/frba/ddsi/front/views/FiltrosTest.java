package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiltrosTest {

    @Test
    void alternarUnaCategoriaLaAgregaSiNoEstabaYLaSacaSiEstaba() {
        Filtros filtros = new Filtros(null, List.of("Alimentos"), null);
        assertEquals(List.of("Alimentos", "Salud"), filtros.alternarCategoria("Salud"));
        assertEquals(List.of(), filtros.alternarCategoria("Alimentos"));
    }

    @Test
    void losChipsDeEstadoTraenElTotalBajoLaClaveVacia() {
        ResumenDeDonaciones resumen = new ResumenDeDonaciones(4, Map.of("EN_DEPOSITO", 2L, "ENTREGADA", 2L),
                Map.of(), Map.of(), 0, 0, 0, 0, 0, Map.of(), 0);

        Map<String, Long> cuentas = resumen.porEstadoConTotal();

        assertEquals(4L, cuentas.get(""));
        assertEquals(2L, cuentas.get("EN_DEPOSITO"));
        assertEquals(2L, cuentas.get("ENTREGADA"));
        assertEquals(0L, cuentas.get("VENCIDA"));
        assertEquals(List.copyOf(cuentas.keySet()).subList(1, cuentas.size()), Filtros.ESTADOS);
    }

    @Test
    void hayAlgunoSoloCuandoSeEligioAlgo() {
        assertFalse(new Filtros(null, null, null).hayAlguno());
        assertFalse(new Filtros("", List.of(), List.of()).hayAlguno());
        assertTrue(new Filtros("VENCIDA", null, null).hayAlguno());
        assertTrue(new Filtros(null, List.of("Salud"), null).hayAlguno());
        assertTrue(new Filtros(null, null, List.of("Arroz")).hayAlguno());
    }
}
