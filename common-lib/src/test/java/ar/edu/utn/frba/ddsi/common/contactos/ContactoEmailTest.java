package ar.edu.utn.frba.ddsi.common.contactos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Se valida la sintaxis, no si el buzón existe: eso se sabe recién al mandar.
class ContactoEmailTest {

    // Un apellido con tilde en un dominio propio es un caso real (RFC 6531).
    @Test
    void unCorreoConTildeEsValido() {
        assertTrue(ContactoEmail.esValido("josé@dominio.com.ar"));
        assertDoesNotThrow(() -> new ContactoEmail("sofíagarcía1520@gmail.com"));
    }

    @Test
    void unCorreoComunSigueSiendoValido() {
        assertTrue(ContactoEmail.esValido("juanperez@gmail.com"));
    }

    @Test
    void sinArrobaNoEsUnCorreo() {
        assertFalse(ContactoEmail.esValido("sin-arroba"));
        assertThrows(IllegalArgumentException.class, () -> new ContactoEmail("sin-arroba"));
    }

    @Test
    void dosArrobasNoEsUnCorreo() {
        assertFalse(ContactoEmail.esValido("dos@@arrobas.com"));
    }

    @Test
    void unEspacioNoEsUnCorreo() {
        assertFalse(ContactoEmail.esValido("espacio en@medio.com"));
    }

    @Test
    void elDominioNecesitaUnPunto() {
        assertFalse(ContactoEmail.esValido("sinpunto@dominio"));
        assertFalse(ContactoEmail.esValido("punto@final."));
    }
}
