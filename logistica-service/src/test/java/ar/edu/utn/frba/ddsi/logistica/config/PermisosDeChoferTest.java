package ar.edu.utn.frba.ddsi.logistica.config;

import ar.edu.utn.frba.ddsi.common.seguridad.Permisos;
import ar.edu.utn.frba.ddsi.common.seguridad.UsuarioAutenticado;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Cómo se vincula el chofer de logística con su usuario de auth-service: el legajo que le da
// logística es el personaId con el que auth-service da de alta el perfil CHOFER, y es el que
// viaja en el token. Con eso el chofer entra a su ficha y a su ruta, y a nada más.
class PermisosDeChoferTest {

    private final Permisos permisos = new Permisos();

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void elChoferEntraASuPropioLegajo() {
        this.autenticar("CHOFER", 1000L);

        assertTrue(permisos.esChofer(1000L));
    }

    @Test
    void elChoferNoEntraAlLegajoDeOtro() {
        this.autenticar("CHOFER", 1000L);

        assertFalse(permisos.esChofer(1001L));
    }

    @Test
    void conOtroRolElLegajoNoAlcanza() {
        this.autenticar("DONANTE", 1000L);

        assertFalse(permisos.esChofer(1000L));
    }

    @Test
    void sinTokenNadieEsChofer() {
        assertFalse(permisos.esChofer(1000L));
    }

    private void autenticar(String rol, Long personaId) {
        UsuarioAutenticado usuario = new UsuarioAutenticado("alguien", rol, personaId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of()));
    }
}
