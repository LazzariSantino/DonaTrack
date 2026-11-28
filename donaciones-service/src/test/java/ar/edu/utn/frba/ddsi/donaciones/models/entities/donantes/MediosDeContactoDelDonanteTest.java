package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoWhatsApp;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.contactos.MedioContacto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Las reglas viven en Donante y no en el servicio: un donante nunca se queda sin medio de
// contacto ni sin uno predeterminado por donde avisarle.
class MediosDeContactoDelDonanteTest {

    private final ContactoEmail correo = new ContactoEmail("juanperez@gmail.com");
    private final ContactoWhatsApp whatsapp = new ContactoWhatsApp("+5491155551234");

    @Test
    void agregarUnMedioNoLoVuelveElPredeterminado() {
        Donante donante = donanteCon(correo);
        donante.agregarMedioDeContacto(whatsapp);
        assertEquals(2, donante.getContactosDisponibles().size());
        assertEquals(MedioContacto.desde(correo), donante.getMedioPredeterminado());
    }

    @Test
    void elMismoTipoYValorNoSeRepite() {
        Donante donante = donanteCon(correo);
        BusinessException error = assertThrows(BusinessException.class,
                () -> donante.agregarMedioDeContacto(new ContactoEmail("JUANPEREZ@gmail.com")));
        assertTrue(error.getMessage().contains("ya está"));
    }

    @Test
    void noSePuedeQuitarElUnicoMedio() {
        Donante donante = donanteCon(correo);
        BusinessException error = assertThrows(BusinessException.class, () -> donante.quitarMedioDeContacto(correo));
        assertTrue(error.getMessage().contains("al menos un medio"));
    }

    @Test
    void noSePuedeQuitarElPredeterminadoSinElegirOtro() {
        Donante donante = donanteCon(correo);
        donante.agregarMedioDeContacto(whatsapp);
        BusinessException error = assertThrows(BusinessException.class, () -> donante.quitarMedioDeContacto(correo));
        assertTrue(error.getMessage().contains("elegí otro"));
    }

    @Test
    void despuesDeElegirOtroElViejoSePuedeQuitar() {
        Donante donante = donanteCon(correo);
        donante.agregarMedioDeContacto(whatsapp);
        donante.cambiarMedioPredeterminado(whatsapp);
        donante.cambiarMedioPredeterminado(correo);
        donante.quitarMedioDeContacto(whatsapp);
        assertEquals(1, donante.getContactosDisponibles().size());
        assertEquals(MedioContacto.desde(correo), donante.getMedioPredeterminado());
    }

    @Test
    void aunqueLosAvisosLleguenPorWhatsAppNoSePuedeQuitarElUnicoCorreo() {
        Donante donante = donanteCon(correo);
        donante.agregarMedioDeContacto(whatsapp);
        donante.cambiarMedioPredeterminado(whatsapp);
        BusinessException error = assertThrows(BusinessException.class, () -> donante.quitarMedioDeContacto(correo));
        assertTrue(error.getMessage().contains("correo es obligatorio"));
        assertEquals(2, donante.getContactosDisponibles().size());
    }

    @Test
    void conOtroCorreoCargadoSePuedeQuitarElPrimero() {
        Donante donante = donanteCon(correo);
        ContactoEmail otro = new ContactoEmail("juan.perez@trabajo.com");
        donante.agregarMedioDeContacto(otro);
        donante.cambiarMedioPredeterminado(otro);
        donante.quitarMedioDeContacto(correo);
        assertEquals(MedioContacto.desde(otro), donante.getMedioPredeterminado());
    }

    @Test
    void unValorQueNoEsDeEseTipoSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> new ContactoWhatsApp("no es un teléfono"));
        assertThrows(IllegalArgumentException.class, () -> new ContactoEmail("sin-arroba"));
    }

    private static Donante donanteCon(ContactoEmail correo) {
        return new Donante(correo) {
            @Override
            public String nombreParaMostrar() {
                return "Juan Pérez";
            }

            @Override
            public Documento documentoIdentificatorio() {
                return new Documento(TipoDocumento.DNI, "30111222");
            }
        };
    }
}
