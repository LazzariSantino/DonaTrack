package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.incentivo.InsigniaPublicaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.PerfilPublicoResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerfilPublicoVistaTest {

    private static final PerfilPublicoResponse BEATRIZ = new PerfilPublicoResponse(7L, "Beatriz Gómez", "Sostenedor", 4,
            List.of(new InsigniaPublicaResponse("Empuje", "Por una primera donación de volumen.",
                    "/subidas/insignias/empuje.png", LocalDateTime.of(2026, 4, 2, 10, 0))),
            LocalDateTime.of(2026, 3, 10, 12, 0), 9, 1500.0, 2);

    @Test
    void sinSesionNoQuedaNingunDatoDeSesion() {
        PerfilPublicoVista vista = PerfilPublicoVista.de(BEATRIZ, false);

        assertTrue(vista.disponible());
        assertFalse(vista.completo());
        assertEquals("Beatriz Gómez", vista.nombre());
        assertEquals("BG", vista.iniciales());
        assertEquals("Sostenedor", vista.categoria());
        assertEquals(4, vista.misionesCumplidas());
        assertNull(vista.donaDesde());
        assertNull(vista.donaciones());
        assertNull(vista.bienes());
        assertNull(vista.mejorPuesto());
        InsigniaPublicaResponse empuje = vista.insignias().getFirst();
        assertEquals("Empuje", empuje.nombre());
        assertEquals("/subidas/insignias/empuje.png", empuje.imagen());
        assertNull(empuje.descripcion());
        assertNull(empuje.obtenidaEn());
    }

    @Test
    void conSesionQuedaTodoFormateado() {
        PerfilPublicoVista vista = PerfilPublicoVista.de(BEATRIZ, true);

        assertTrue(vista.completo());
        assertEquals("Dona desde marzo 2026", vista.donaDesde());
        assertEquals(9, vista.donaciones());
        assertEquals("1.500 bienes", vista.bienes());
        assertEquals(2, vista.mejorPuesto());
        assertEquals("Por una primera donación de volumen.", vista.insignias().getFirst().descripcion());
    }

    @Test
    void noDisponibleNoTraeDatos() {
        PerfilPublicoVista vista = PerfilPublicoVista.noDisponible();

        assertFalse(vista.disponible());
        assertNull(vista.nombre());
        assertTrue(vista.insignias().isEmpty());
    }
}
