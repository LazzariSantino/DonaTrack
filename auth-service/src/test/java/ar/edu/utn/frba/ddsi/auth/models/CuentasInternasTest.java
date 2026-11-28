package ar.edu.utn.frba.ddsi.auth.models;

import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Perfil;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CuentasInternasTest {

    @Test
    void unaCuentaDeChoferNoSumaOtrosPerfiles() {
        Usuario chofer = new Usuario("chofer.uno", "chofer.uno@donatrack.org", "hash");
        chofer.agregarPerfil(new Perfil(Rol.CHOFER, 7L));

        assertTrue(chofer.esCuentaInterna());
        assertThrows(IllegalArgumentException.class, () -> chofer.agregarPerfil(new Perfil(Rol.DONANTE, 8L)));
        assertEquals(1, chofer.getPerfiles().size());
    }

    @Test
    void unaCuentaDeAdminNoSumaOtrosPerfiles() {
        Usuario admin = new Usuario("admin.dos", "admin.dos@donatrack.org", "hash");
        admin.agregarPerfil(new Perfil(Rol.ADMIN, null));

        assertThrows(IllegalArgumentException.class, () -> admin.agregarPerfil(new Perfil(Rol.ENTIDAD, 9L)));
    }

    @Test
    void unDonantePuedeSumarElPerfilDeEntidad() {
        Usuario donante = new Usuario("ana.perez", "ana@donatrack.org", "hash");
        donante.agregarPerfil(new Perfil(Rol.DONANTE, 1L));
        donante.agregarPerfil(new Perfil(Rol.ENTIDAD, 2L));

        assertFalse(donante.esCuentaInterna());
        assertEquals(2, donante.getPerfiles().size());
    }
}
