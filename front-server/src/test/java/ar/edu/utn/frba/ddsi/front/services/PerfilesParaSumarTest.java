package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.PerfilResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerfilesParaSumarTest {

    private final SesionService sesiones = new SesionService();

    @Test
    void elAdminYElChoferNoSumanPerfiles() {
        assertTrue(sesiones.rolesParaSumar(conPerfiles(new PerfilResponse("ADMIN", null))).isEmpty());
        assertTrue(sesiones.rolesParaSumar(conPerfiles(new PerfilResponse("CHOFER", 7L))).isEmpty());
    }

    @Test
    void unDonantePuedeSumarElDeEntidadYUnaEntidadElDeDonante() {
        assertEquals(List.of("ENTIDAD"), sesiones.rolesParaSumar(conPerfiles(new PerfilResponse("DONANTE", 1L))));
        assertEquals(List.of("DONANTE"), sesiones.rolesParaSumar(conPerfiles(new PerfilResponse("ENTIDAD", 2L))));
    }

    private static MockHttpSession conPerfiles(PerfilResponse... perfiles) {
        MockHttpSession sesion = new MockHttpSession();
        sesion.setAttribute(SesionService.PERFILES, List.of(perfiles));
        return sesion;
    }
}
