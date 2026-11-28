package ar.edu.utn.frba.ddsi.front.dto.logistica;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UbicacionResponseTest {

    @Test
    void unaPosicionRecienteConVelocidadEstaEnMovimiento() {
        assertEquals("En movimiento", UbicacionResponse.marchaDe(posicion(30.0, 2)));
    }

    @Test
    void unaPosicionRecienteSinVelocidadEstaDetenida() {
        assertEquals("Detenido", UbicacionResponse.marchaDe(posicion(0.0, 2)));
    }

    @Test
    void pasadosQuinceMinutosSinReportarQuedaSinSenal() {
        assertEquals("Sin señal", UbicacionResponse.marchaDe(posicion(30.0, 16)));
        assertEquals("p-mute", UbicacionResponse.claseDeLaMarchaDe(posicion(30.0, 16)));
    }

    @Test
    void sinNingunaPosicionQuedaSinSenal() {
        assertEquals("Sin señal", UbicacionResponse.marchaDe(null));
    }

    private static UbicacionResponse posicion(double velocidad, int minutosAtras) {
        return new UbicacionResponse(-34.6, -58.4, velocidad, LocalDateTime.now().minusMinutes(minutosAtras));
    }
}
