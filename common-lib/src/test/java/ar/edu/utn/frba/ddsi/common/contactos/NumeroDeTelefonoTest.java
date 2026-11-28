package ar.edu.utn.frba.ddsi.common.contactos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NumeroDeTelefonoTest {

    @Test
    void seAceptaEscritoComoLoEscribeLaGenteYSeGuardaSinSeparadores() {
        assertEquals("+541155551234", new ContactoSMS("+54 11 5555-1234").getValor());
        assertEquals("+5491155551234", new ContactoWhatsApp("+54 9 11 5555-1234").getValor());
        assertEquals("01140001234", new ContactoSMS("(011) 4000.1234").getValor());
    }

    @Test
    void elMismoNumeroConOtroFormatoEsElMismoContacto() {
        assertEquals(new ContactoWhatsApp("+54 9 11 5555-1234"), new ContactoWhatsApp("+5491155551234"));
    }

    @Test
    void unNumeroCortoOConLetrasSeRechaza() {
        assertFalse(NumeroDeTelefono.esValido("5555-1234"));
        assertFalse(NumeroDeTelefono.esValido("11 5555 ABCD"));
        assertTrue(NumeroDeTelefono.esValido("11 5555-1234"));
        assertThrows(IllegalArgumentException.class, () -> new ContactoSMS("12345"));
    }
}
