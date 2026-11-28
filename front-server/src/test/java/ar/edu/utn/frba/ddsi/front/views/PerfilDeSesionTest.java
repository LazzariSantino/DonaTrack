package ar.edu.utn.frba.ddsi.front.views;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerfilDeSesionTest {

    @Test
    void lasInicialesSonLasDelNombreYElApellido() {
        assertEquals("JP", PerfilDeSesion.de("DONANTE", 1L, "Juan Pérez", null).iniciales());
    }

    @Test
    void unNombreDeUnaSolaPalabraUsaSusDosPrimerasLetras() {
        assertEquals("AD", PerfilDeSesion.de("DONANTE", 1L, "Adriana", null).iniciales());
    }

    @Test
    void unaRazonSocialLargaNoRompeLasIniciales() {
        PerfilDeSesion entidad = PerfilDeSesion.de("ENTIDAD", 2L,
                "  Asociación Civil Comedor Comunitario Los Girasoles de Barracas  ", null);
        assertEquals("AC", entidad.iniciales());
    }

    @Test
    void elAdministradorNoTieneFicha() {
        PerfilDeSesion admin = PerfilDeSesion.de("ADMIN", null, "Panel DonaTrack", "admin@donatrack.org");
        assertFalse(admin.tieneFicha());
        assertEquals("Administración", admin.nombre());
    }

    @Test
    void elDonanteTieneFichaYEntraPorElPanel() {
        PerfilDeSesion donante = PerfilDeSesion.de("DONANTE", 1L, "Juan Pérez", "juanperez@gmail.com");
        assertTrue(donante.tieneFicha());
        assertEquals("/panel", donante.inicio());
        assertEquals("/perfil", donante.fichaHref());
    }
}
