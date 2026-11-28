package ar.edu.utn.frba.ddsi.front.dto.entidad;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntidadPerfilFormTest {

    private final EntidadResponse girasoles = new EntidadResponse(1L, "COMEDOR_COMUNITARIO", "Comedor Los Girasoles",
            "Av. Amancio Alcorta", 2340, null, null, "Barracas", "Ciudad Autónoma de Buenos Aires", "C1283",
            "+541143000000", List.of("juanperez@gmail.com"), -34.64, -58.39, "WHATSAPP");

    @Test
    void cambiarSoloElContactoNoMudaLaDireccion() {
        EntidadPerfilForm form = EntidadPerfilForm.de(girasoles);
        form.setMedioDeContacto("+54 11 4300-1111");
        assertFalse(form.mudaLaDireccion(girasoles));
    }

    @Test
    void otraAlturaUOtraLocalidadSiLaMudan() {
        EntidadPerfilForm otraAltura = EntidadPerfilForm.de(girasoles);
        otraAltura.setDireccion("Av. Amancio Alcorta 2400");
        assertTrue(otraAltura.mudaLaDireccion(girasoles));

        EntidadPerfilForm otraLocalidad = EntidadPerfilForm.de(girasoles);
        otraLocalidad.setLocalidad("Parque Patricios");
        assertTrue(otraLocalidad.mudaLaDireccion(girasoles));
    }

    @Test
    void lasMayusculasYLosEspaciosNoCuentanComoMudanza() {
        EntidadPerfilForm form = EntidadPerfilForm.de(girasoles);
        form.setLocalidad("  barracas ");
        assertFalse(form.mudaLaDireccion(girasoles));
    }

    @Test
    void elFormularioArrancaConElTipoDeContactoDeLaEntidad() {
        assertEquals("WHATSAPP", EntidadPerfilForm.de(girasoles).getTipoMedioDeContacto());
    }

    // Un número es válido tanto para SMS como para WhatsApp: el tipo lo elige la entidad.
    @Test
    void unNumeroPuedeQuedarComoSmsYSeLimpia() {
        EntidadPerfilForm form = EntidadPerfilForm.de(girasoles);
        form.setTipoMedioDeContacto("SMS");
        form.setMedioDeContacto("+54 11 4300-1111");

        assertFalse(form.datosFaltantes().containsKey("medioDeContacto"));
        assertEquals("+541143001111", form.medioNormalizado());
    }

    @Test
    void elValorTieneQueCorresponderAlTipoElegido() {
        EntidadPerfilForm correoConNumero = EntidadPerfilForm.de(girasoles);
        correoConNumero.setTipoMedioDeContacto("EMAIL");
        assertTrue(correoConNumero.datosFaltantes().containsKey("medioDeContacto"));

        EntidadPerfilForm whatsappConCorreo = EntidadPerfilForm.de(girasoles);
        whatsappConCorreo.setMedioDeContacto("comedor@gmail.com");
        assertTrue(whatsappConCorreo.datosFaltantes().containsKey("medioDeContacto"));

        EntidadPerfilForm correo = EntidadPerfilForm.de(girasoles);
        correo.setTipoMedioDeContacto("EMAIL");
        correo.setMedioDeContacto(" comedor@gmail.com ");
        assertFalse(correo.datosFaltantes().containsKey("medioDeContacto"));
        assertEquals("comedor@gmail.com", correo.medioNormalizado());
    }

}
