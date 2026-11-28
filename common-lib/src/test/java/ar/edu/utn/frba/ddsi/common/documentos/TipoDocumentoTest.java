package ar.edu.utn.frba.ddsi.common.documentos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Los CUIT son del padrón real de donantes: los 6.055 del archivo pasan esta regla.
class TipoDocumentoTest {

    @Test
    void elCuitSeNormalizaConYSinGuiones() {
        assertEquals("30522353503", TipoDocumento.CUIT.normalizar("30-52235350-3"));
        assertEquals("30522353503", TipoDocumento.CUIT.normalizar("30522353503"));
        assertEquals("30522353503", TipoDocumento.CUIT.normalizar(" 30 52235350 3 "));
    }

    @Test
    void unCuitDelPadronEsValido() {
        assertTrue(TipoDocumento.CUIT.esValido("30522353503"));
        assertTrue(TipoDocumento.CUIT.esValido(TipoDocumento.CUIT.normalizar("30-43273328-5")));
        assertTrue(TipoDocumento.CUIT.esValido(TipoDocumento.CUIT.normalizar("30-87701200-6")));
    }

    @Test
    void unCuitConElVerificadorCambiadoSeRechaza() {
        assertEquals("el dígito verificador del CUIT no es correcto",
                TipoDocumento.CUIT.motivoDelRechazo(TipoDocumento.CUIT.normalizar("30-52235350-4")));
    }

    @Test
    void unCuitCortoDiceCuantosDigitosTiene() {
        assertEquals("el CUIT tiene 10 dígitos y debería tener 11",
                TipoDocumento.CUIT.motivoDelRechazo(TipoDocumento.CUIT.normalizar("30-5223535-3")));
    }

    @Test
    void elCuilSeValidaComoElCuitPeroDiceCuil() {
        assertTrue(TipoDocumento.CUIL.esValido(TipoDocumento.CUIL.normalizar("20-11780798-4")));
        assertEquals("el dígito verificador del CUIL no es correcto",
                TipoDocumento.CUIL.motivoDelRechazo(TipoDocumento.CUIL.normalizar("20-11780798-5")));
    }

    @Test
    void elCuitSeMuestraConGuiones() {
        assertEquals("30-52235350-3", TipoDocumento.CUIT.formatear("30522353503"));
    }

    @Test
    void elDniSonSieteUOchoDigitos() {
        assertNull(TipoDocumento.DNI.motivoDelRechazo("28456905"));
        assertNull(TipoDocumento.DNI.motivoDelRechazo("1178079"));
        assertEquals("28456905", TipoDocumento.DNI.normalizar("28.456.905"));
        assertEquals("el DNI tiene 5 dígitos y debería tener entre 7 y 8",
                TipoDocumento.DNI.motivoDelRechazo(TipoDocumento.DNI.normalizar("12345")));
    }

    // Una letra en medio de un DNI es un error de tipeo: no se descarta en silencio.
    @Test
    void unDniConLetrasSeRechaza() {
        assertEquals("el DNI tiene caracteres que no son números",
                TipoDocumento.DNI.motivoDelRechazo(TipoDocumento.DNI.normalizar("12a45678")));
    }

    @Test
    void elTipoLlegaComoTextoYPuedeNoExistir() {
        assertEquals(TipoDocumento.CUIT, TipoDocumento.de(" cuit ").orElseThrow());
        assertTrue(TipoDocumento.de("LC").isEmpty());
    }

    @Test
    void elPasaporteEsAlfanumerico() {
        assertEquals("AAB123456", TipoDocumento.PASAPORTE.normalizar(" aab 123456 "));
        assertTrue(TipoDocumento.PASAPORTE.esValido("AAB123456"));
        assertEquals("el pasaporte tiene caracteres que no corresponden",
                TipoDocumento.PASAPORTE.motivoDelRechazo(TipoDocumento.PASAPORTE.normalizar("AB-12345!")));
        assertFalse(TipoDocumento.PASAPORTE.esValido("AB12"));
    }
}
