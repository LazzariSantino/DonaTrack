package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentoTest {

    // Se guarda normalizado: el mismo CUIT escrito de dos formas es el mismo donante.
    @Test
    void dosDocumentosEscritosDistintoSonElMismo() {
        Documento conGuiones = new Documento(TipoDocumento.CUIT, "30-52235350-3");
        Documento sinGuiones = new Documento(TipoDocumento.CUIT, "30522353503");

        assertEquals(conGuiones, sinGuiones);
        assertEquals(conGuiones.hashCode(), sinGuiones.hashCode());
        assertEquals("30522353503", conGuiones.numero());
    }

    @Test
    void seMuestraConLosSeparadoresDeSuTipo() {
        assertEquals("30-52235350-3", new Documento(TipoDocumento.CUIT, "30522353503").numeroFormateado());
        assertEquals("28456905", new Documento(TipoDocumento.DNI, "28.456.905").numeroFormateado());
    }

    @Test
    void unCuitInvalidoNoSeConstruye() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> new Documento(TipoDocumento.CUIT, "30-52235350-4"));

        assertEquals("El dígito verificador del CUIT no es correcto.", error.getMessage());
    }

    @Test
    void elMismoNumeroEscritoDeOtraFormaEsElMismoDocumento() {
        Documento guardado = new Documento(TipoDocumento.CUIT, "30522353503");

        assertTrue(guardado.esElMismo(TipoDocumento.CUIT, "30-52235350-3"));
        assertFalse(guardado.esElMismo(TipoDocumento.CUIL, "30-52235350-3"));
    }

    // Un CUIT cargado antes de la validación no traba la edición del resto del perfil.
    @Test
    void editarUnaJuridicaConSuCuitViejoNoLoRevalida() {
        PersonaJuridica juridica = new PersonaJuridica("Distribuidora del Sur S.A.", null, null, "30-52235350-3", null);
        org.springframework.test.util.ReflectionTestUtils.setField(juridica, "cuit", "30712345679");

        juridica.setCuit("30712345679");

        assertEquals("30-71234567-9", juridica.cuitFormateado());
        assertThrows(BusinessException.class, () -> juridica.setCuit("30-71234567-8"));
    }
}
