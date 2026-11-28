package ar.edu.utn.frba.ddsi.front.views;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FilaDelCsvTest {

    @Test
    void laVistaPreviaDiceQuePasaEnCadaFila() {
        List<FilaDelCsv> filas = FilaDelCsv.leer("""
                TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono
                JURIDICA,CUIT,30522353503,Patagonia Foods S.A.,patagonia@mail.com,+54 11 4489-7917
                HUMANA,DNI,11780798,Benjamín Castro,benjamíncastro8929@yahoo.com,+54 11 4379-4026

                JURIDICA,CUIT,30-52235350-4,Sur Digital S.A.S.,sur@mail.com,+54 11 4883-6922
                HUMANA,DNI,28456905,Eva Ruiz,eva-sin-arroba.com,+54 11 5555-5557
                """);

        assertEquals(2, filas.get(0).numero());
        assertNull(filas.get(0).error());
        assertEquals("CUIT 30-52235350-3", filas.get(0).documento());
        assertNull(filas.get(1).error());
        assertEquals(5, filas.get(2).numero());
        assertEquals("el dígito verificador del CUIT no es correcto", filas.get(2).error());
        assertEquals("correo inválido", filas.get(3).error());
    }
}
