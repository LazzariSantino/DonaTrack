package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Cada condición decide qué dato pide y si el bien puede vencerse. Nadie pregunta "si es
// perecedero": se le pregunta a la condición.
class CondicionDelBienTest {

    private final CondicionDelBien perecedero = new Perecedero();
    private final CondicionDelBien durable = new Durable();
    private final LocalDate hoy = LocalDate.of(2026, 10, 10);

    @Test
    void elPerecederoDevuelveLaFechaDeVencimientoCargada() {
        LocalDate vence = LocalDate.now().plusMonths(2);
        assertEquals(vence, perecedero.vencimientoDe(vence.toString()));
    }

    @Test
    void elPerecederoQueVenceHoySeAcepta() {
        assertEquals(LocalDate.now(), perecedero.vencimientoDe(LocalDate.now().toString()));
    }

    @Test
    void elPerecederoYaVencidoSeRechaza() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> perecedero.vencimientoDe(LocalDate.now().minusDays(1).toString()));
        assertTrue(error.getMessage().contains("ya pasó"));
    }

    @Test
    void elPerecederoSinFechaDeVencimientoSeRechaza() {
        BusinessException sinValor = assertThrows(BusinessException.class, () -> perecedero.vencimientoDe(null));
        BusinessException vacio = assertThrows(BusinessException.class, () -> perecedero.vencimientoDe(""));
        assertTrue(sinValor.getMessage().contains("perecedero"));
        assertTrue(vacio.getMessage().contains("perecedero"));
    }

    @Test
    void elPerecederoConLaFechaEnOtroFormatoSeRechaza() {
        BusinessException error = assertThrows(BusinessException.class, () -> perecedero.vencimientoDe("31/12/2026"));
        assertTrue(error.getMessage().contains("AAAA-MM-DD"));
    }

    @Test
    void alPerecederoNoLeAplicaElEstadoFisico() {
        assertNull(perecedero.estadoFisicoDe("NUEVO"));
    }

    @Test
    void elDurableDevuelveElEstadoFisicoCargado() {
        assertEquals(EstadoBien.USADO, durable.estadoFisicoDe("USADO"));
    }

    @Test
    void elDurableSinEstadoFisicoSeRechaza() {
        BusinessException error = assertThrows(BusinessException.class, () -> durable.estadoFisicoDe(null));
        assertTrue(error.getMessage().contains("durable"));
    }

    @Test
    void elDurableNoVence() {
        assertNull(durable.vencimientoDe("2026-12-31"));
    }

    @Test
    void elPerecederoEstaVencidoSiLaFechaYaPaso() {
        assertTrue(perecedero.vencidoAl(hoy.minusDays(1), hoy));
        assertFalse(perecedero.vencidoAl(hoy.plusDays(30), hoy));
    }

    // Lo que justifica el polimorfismo: el durable ni mira la fecha.
    @Test
    void elDurableNuncaEstaVencido() {
        assertFalse(durable.vencidoAl(hoy.minusYears(5), hoy));
        assertFalse(durable.vencidoAl(hoy.plusDays(1), hoy));
        assertFalse(durable.vencidoAl(null, hoy));
    }
}
