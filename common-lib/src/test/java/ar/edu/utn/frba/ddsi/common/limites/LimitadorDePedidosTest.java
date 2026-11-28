package ar.edu.utn.frba.ddsi.common.limites;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimitadorDePedidosTest {

    private final RelojDePrueba reloj = new RelojDePrueba();
    private final LimitadorDePedidos cincoPorMinuto = new LimitadorDePedidos(5, Duration.ofMinutes(1), reloj);

    @Test
    void dejaPasarHastaElLimiteYRechazaElSiguiente() {
        for (int i = 0; i < 5; i++) {
            assertTrue(cincoPorMinuto.intentar("10.0.0.1").permitido());
        }

        LimitadorDePedidos.Decision sexto = cincoPorMinuto.intentar("10.0.0.1");
        assertFalse(sexto.permitido());
        // Una ficha vuelve cada 12 segundos (5 por minuto).
        assertEquals(12, sexto.segundosParaReintentar());
    }

    @Test
    void cadaClaveTieneSuPropioBalde() {
        for (int i = 0; i < 5; i++) {
            cincoPorMinuto.intentar("10.0.0.1");
        }

        assertFalse(cincoPorMinuto.intentar("10.0.0.1").permitido());
        assertTrue(cincoPorMinuto.intentar("10.0.0.2").permitido());
    }

    @Test
    void lasFichasVuelvenConElTiempo() {
        for (int i = 0; i < 5; i++) {
            cincoPorMinuto.intentar("10.0.0.1");
        }

        reloj.avanzar(Duration.ofSeconds(12));
        assertTrue(cincoPorMinuto.intentar("10.0.0.1").permitido());
        assertFalse(cincoPorMinuto.intentar("10.0.0.1").permitido());

        reloj.avanzar(Duration.ofMinutes(1));
        for (int i = 0; i < 5; i++) {
            assertTrue(cincoPorMinuto.intentar("10.0.0.1").permitido());
        }
    }

    // Esperar mucho no acumula más fichas que la capacidad: no se puede "ahorrar" para una ráfaga.
    @Test
    void elBaldeNoPasaDeSuCapacidad() {
        reloj.avanzar(Duration.ofHours(1));
        for (int i = 0; i < 5; i++) {
            assertTrue(cincoPorMinuto.intentar("10.0.0.1").permitido());
        }
        assertFalse(cincoPorMinuto.intentar("10.0.0.1").permitido());
    }

    @Test
    void losBaldesQueYaSeLlenaronSeDescartan() {
        for (int i = 0; i < 999; i++) {
            cincoPorMinuto.intentar("10.0.0." + i);
        }
        reloj.avanzar(Duration.ofMinutes(1));

        // El pedido mil dispara la limpieza: sólo queda el balde que acaba de gastar una ficha.
        cincoPorMinuto.intentar("10.0.1.1");

        assertEquals(1, cincoPorMinuto.baldesEnMemoria());
    }

    @Test
    void noAceptaUnLimiteSinCapacidadOSinPeriodo() {
        assertThrows(IllegalArgumentException.class, () -> new LimitadorDePedidos(0, Duration.ofMinutes(1)));
        assertThrows(IllegalArgumentException.class, () -> new LimitadorDePedidos(5, Duration.ZERO));
    }

    private static final class RelojDePrueba extends Clock {
        private Instant ahora = Instant.parse("2026-11-22T12:00:00Z");

        void avanzar(Duration cuanto) {
            ahora = ahora.plus(cuanto);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }
}
