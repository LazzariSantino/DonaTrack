package ar.edu.utn.frba.ddsi.common.padron;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// La regla con la que la vista previa promete qué entra y la importación decide qué entra.
class FilaDelPadronTest {

    @Test
    void unaFilaDelPadronRealSeImporta() {
        assertNull(motivo("JURIDICA,CUIT,30-52235350-3,Santa Fe Industrial Fundación,santafeindustrial8180@yahoo.com,+54 11 4724-2388"));
        assertNull(motivo("HUMANA,DNI,28456905,Ana Navarro,ana@mail.com,+54 11 5181-9600"));
    }

    @Test
    void unCorreoConTildeSeImporta() {
        assertNull(motivo("HUMANA,DNI,11780798,Benjamín Castro,benjamíncastro8929@yahoo.com,+54 11 4379-4026"));
    }

    @Test
    void cadaErrorDiceQuePasa() {
        assertEquals("el dígito verificador del CUIT no es correcto",
                motivo("JURIDICA,CUIT,30-52235350-4,Sur Digital S.A.S.,sur@mail.com,+54 11 4883-6922"));
        assertEquals("el DNI tiene 5 dígitos y debería tener entre 7 y 8",
                motivo("HUMANA,DNI,12345,Ana Gómez,ana@mail.com,+54 11 5555-5555"));
        assertEquals("tipo de documento desconocido: 'LC'",
                motivo("HUMANA,LC,1234567,Luis Sosa,luis@mail.com,+54 11 5555-5556"));
        assertEquals("correo inválido",
                motivo("HUMANA,DNI,28456905,Eva Ruiz,eva-sin-arroba.com,+54 11 5555-5557"));
        assertEquals("tipo de persona desconocido: 'EMPRESA'",
                motivo("EMPRESA,CUIT,30-52235350-3,Una S.A.,una@mail.com,"));
        assertEquals("falta el nombre o la razón social",
                motivo("HUMANA,DNI,28456905,,eva@mail.com,"));
        assertEquals("teléfono inválido",
                motivo("HUMANA,DNI,28456905,Eva Ruiz,eva@mail.com,1234"));
    }

    // Una línea corta no tumba el archivo entero: esa fila se omite y las demás entran.
    @Test
    void unaLineaCortaEsUnaFilaConError() {
        assertEquals("faltan columnas (tiene 3 de 6)", motivo("HUMANA,DNI,28456905"));
    }

    @Test
    void unaPersonaJuridicaSeIdentificaConSuCuit() {
        assertEquals("una persona jurídica se identifica con su CUIT, no con DNI",
                motivo("JURIDICA,DNI,28456905,Una S.A.,una@mail.com,"));
    }

    @Test
    void elTelefonoEsOpcional() {
        assertNull(motivo("HUMANA,PASAPORTE,AAB123456,Con Pasaporte,pasaporte@mail.com,"));
    }

    @Test
    void elDocumentoSeMuestraComoLoVaAGuardarElSistema() {
        assertEquals("30-52235350-3", FilaDelPadron.de(2, "JURIDICA,CUIT,30522353503,Sin Guiones S.A.,a@b.com,").documentoFormateado());
        assertEquals("12345", FilaDelPadron.de(2, "HUMANA,DNI,12345,Corto,a@b.com,").documentoFormateado());
    }

    @Test
    void laNumeracionEsLaDeLaPlanilla() {
        java.util.List<FilaDelPadron> filas = FilaDelPadron.leer("""
                \uFEFFTipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono
                HUMANA,DNI,28456905,Ana Navarro,ana@mail.com,

                HUMANA,DNI,11780798,Benjamín Castro,benjamin@mail.com,
                """);

        assertEquals(2, filas.size());
        assertEquals(2, filas.get(0).numero());
        assertEquals(4, filas.get(1).numero());
    }

    @Test
    void elNombreDeUnaPersonaSeSeparaDelApellido() {
        assertEquals("Ana", fila("Ana Pérez").nombreDePila());
        assertEquals("Pérez", fila("Ana Pérez").apellido());
        assertEquals("María José", fila("María José  Gómez").nombreDePila());
        assertEquals("Gómez", fila("María José  Gómez").apellido());
        assertEquals("Juan", fila("Juan de la Fuente").nombreDePila());
        assertEquals("de la Fuente", fila("Juan de la Fuente").apellido());
        assertEquals("Cher", fila("Cher").nombreDePila());
        assertNull(fila("Cher").apellido());
    }

    private static FilaDelPadron fila(String nombre) {
        return FilaDelPadron.de(2, "HUMANA,DNI,28456905," + nombre + ",ana@mail.com,");
    }

    private static String motivo(String linea) {
        return FilaDelPadron.de(2, linea).motivoDelRechazo();
    }
}
