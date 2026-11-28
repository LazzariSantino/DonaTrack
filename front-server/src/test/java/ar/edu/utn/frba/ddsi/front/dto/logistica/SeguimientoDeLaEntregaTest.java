package ar.edu.utn.frba.ddsi.front.dto.logistica;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeguimientoDeLaEntregaTest {

    private static final UbicacionResponse POSICION = new UbicacionResponse(-34.6, -58.4, 20.0, LocalDateTime.now());

    @Test
    void enCaminoSeSigueAlCamion() {
        EntregaResponse entrega = entrega("EN_TRASLADO", POSICION);

        assertTrue(entrega.muestraElCamion());
        assertEquals("Seguimiento de la entrega", entrega.tituloDelSeguimiento());
        assertEquals("Va a", entrega.verboDelDestino());
    }

    @Test
    void unaEntregaQueYaLlegoNoMuestraCamionYDiceCuandoLlego() {
        EntregaResponse entrega = entrega("ENTREGADA", POSICION);

        assertFalse(entrega.muestraElCamion());
        assertEquals("La entrega llegó a destino", entrega.tituloDelSeguimiento());
        assertEquals("La entidad la recibió el 10/10 a las 04:38. El recorrido terminó, así que ya no hay un camión que seguir.",
                entrega.bajadaDelSeguimiento());
        assertEquals("Llegó a", entrega.verboDelDestino());
    }

    @Test
    void enCaminoSinPosicionNoInventaUnCamion() {
        assertFalse(entrega("EN_TRASLADO", null).muestraElCamion());
    }

    private EntregaResponse entrega(String estado, UbicacionResponse ubicacion) {
        return new EntregaResponse("e1", 1L, "c1", estado, null, List.of(7L), ubicacion, List.of(), "token",
                LocalDateTime.of(2026, 10, 10, 4, 38));
    }
}
