package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.PerfilResponse;
import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SesionServiceTest {

    private final SesionService sesionService = new SesionService();

    @Test
    void alEntrarOtraCuentaNoQuedanLosPerfilesDeLaAnterior() {
        MockHttpSession sesion = new MockHttpSession();
        sesionService.guardar(sesion, "carlagimenez", tokens("DONANTE", 3L));
        sesionService.guardarPerfilesDescriptos(sesion,
                List.of(PerfilDeSesion.de("DONANTE", 3L, "Carla Giménez", null)));

        sesionService.guardar(sesion, "otra", tokens("DONANTE", 20007L));

        assertTrue(sesionService.perfilesDescriptos(sesion).isEmpty());
        assertEquals(20007L, sesionService.personaIdActiva(sesion));
    }

    private TokenResponse tokens(String rol, Long personaId) {
        return new TokenResponse("access", "refresh", rol, personaId, List.of(new PerfilResponse(rol, personaId)));
    }
}
