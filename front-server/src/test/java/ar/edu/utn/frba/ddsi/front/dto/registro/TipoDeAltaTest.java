package ar.edu.utn.frba.ddsi.front.dto.registro;

import ar.edu.utn.frba.ddsi.front.services.GeocodificadorService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TipoDeAltaTest {

    private final GeocodificadorService geocodificador = mock(GeocodificadorService.class);

    @Test
    void elFormularioEligeElCaminoPorLoQueSeMarco() {
        assertEquals(TipoDeAlta.PERSONA_HUMANA, RegistroFormTest.humana().tipoDeAlta());
        assertEquals(TipoDeAlta.PERSONA_JURIDICA, RegistroFormTest.juridica().tipoDeAlta());
        assertEquals(TipoDeAlta.ENTIDAD, RegistroFormTest.entidad().tipoDeAlta());
    }

    @Test
    void unaPersonaHumanaNaceComoDonanteConSuDomicilio() {
        TipoDeAlta alta = TipoDeAlta.PERSONA_HUMANA;
        Map<String, Object> cuerpo = alta.cuerpo(RegistroFormTest.humana(), geocodificador);

        assertEquals("/donantes", alta.recurso());
        assertEquals("DONANTE", alta.rolDelUsuario());
        assertEquals("ana@mail.com", cuerpo.get("medioDeContacto"));
        assertEquals(Map.ofEntries(
                Map.entry("type", "humana"), Map.entry("nombre", "Ana"), Map.entry("apellido", "Gómez"),
                Map.entry("documento", "28.456.905"),
                Map.entry("fechaDeNacimiento", "1995-04-12"),
                Map.entry("genero", "FEMENINO"), Map.entry("calle", "Av. Medrano"), Map.entry("altura", 951),
                Map.entry("localidad", "Almagro"), Map.entry("provincia", "CABA"), Map.entry("codPostal", "C1179")),
                cuerpo.get("detalle"));
    }

    @Test
    void unaPersonaJuridicaLlevaASuRepresentanteConElCorreoDeLaOrganizacion() {
        TipoDeAlta alta = TipoDeAlta.PERSONA_JURIDICA;
        Map<String, Object> cuerpo = alta.cuerpo(RegistroFormTest.juridica(), geocodificador);

        assertEquals("/donantes", alta.recurso());
        assertEquals("DONANTE", alta.rolDelUsuario());
        assertEquals(Map.of(
                "type", "juridica", "razonSocial", "Distribuidora del Sur S.A.", "tipo", "EMPRESA",
                "rubro", "Alimentos", "cuit", "30-71234567-1",
                "representantes", List.of(Map.of("nombre", "Juan", "apellido", "Pérez", "medioDeContacto", "org@mail.com"))),
                cuerpo.get("detalle"));
    }

    @Test
    void elDonanteLlevaSusOtrosMediosYElQueEligioParaLosAvisos() {
        RegistroForm form = RegistroFormTest.humana();
        form.setTelefono("+54 11 5555-1234");
        form.setMedioPredeterminado("telefono");

        Map<String, Object> cuerpo = TipoDeAlta.PERSONA_HUMANA.cuerpo(form, geocodificador);

        assertEquals(List.of(Map.of("tipo", "SMS", "valor", "+54 11 5555-1234")), cuerpo.get("otrosMedios"));
        assertEquals("SMS", cuerpo.get("medioPredeterminado"));
    }

    @Test
    void losRepresentantesCargadosViajanConLaOrganizacion() {
        RegistroForm form = RegistroFormTest.juridica();
        form.setRepresentante(null);
        form.getRepresentantes().add(RegistroFormTest.representante("Laura", "Paz", "laura@org.com"));
        form.getRepresentantes().add(new RepresentanteForm());

        Map<?, ?> detalle = (Map<?, ?>) TipoDeAlta.PERSONA_JURIDICA.cuerpo(form, geocodificador).get("detalle");

        assertEquals(List.of(Map.of("nombre", "Laura", "apellido", "Paz", "medioDeContacto", "laura@org.com")),
                detalle.get("representantes"));
    }

    @Test
    void laEntidadSumaLosCorreosDeSusRepresentantesSinRepetir() {
        RegistroForm form = RegistroFormTest.entidad();
        form.getRepresentantes().add(RegistroFormTest.representante(null, null, "ana@comedor.org"));
        form.getRepresentantes().add(RegistroFormTest.representante(null, null, "COMEDOR@mail.com"));

        Map<String, Object> cuerpo = TipoDeAlta.ENTIDAD.cuerpo(form, geocodificador);

        assertEquals(List.of("comedor@mail.com", "ana@comedor.org"), cuerpo.get("correosPersonasRepresentantes"));
    }

    @Test
    void unaEntidadNaceUbicadaEnElMapa() {
        when(geocodificador.coordenadasDe(anyString(), any(), anyString(), anyString()))
                .thenReturn(Optional.of(new GeocodificadorService.Coordenadas(-34.64, -58.38)));
        TipoDeAlta alta = TipoDeAlta.ENTIDAD;

        Map<String, Object> cuerpo = alta.cuerpo(RegistroFormTest.entidad(), geocodificador);

        assertEquals("/entidades", alta.recurso());
        assertEquals("ENTIDAD", alta.rolDelUsuario());
        assertEquals(Map.ofEntries(
                Map.entry("latitud", -34.64), Map.entry("longitud", -58.38), Map.entry("tipo", "COMEDOR"),
                Map.entry("razonSocial", "Comedor Los Girasoles"), Map.entry("calle", "Av. Amancio Alcorta"),
                Map.entry("altura", 2340), Map.entry("departamento", "PB A"), Map.entry("localidad", "Barracas"),
                Map.entry("provincia", "CABA"), Map.entry("codPostal", "C1283"),
                Map.entry("medioDeContacto", "+541143000000"), Map.entry("tipoMedioDeContacto", "WHATSAPP"),
                Map.entry("correosPersonasRepresentantes", List.of("comedor@mail.com"))), cuerpo);
    }

    // El teléfono de la entidad puede recibir los avisos por SMS en lugar de WhatsApp.
    @Test
    void laEntidadEligeSiElTelefonoRecibeLosAvisosPorSms() {
        when(geocodificador.coordenadasDe(anyString(), any(), anyString(), anyString())).thenReturn(Optional.empty());
        RegistroForm form = RegistroFormTest.entidad();
        form.setCanalTelefonoEntidad("SMS");

        assertEquals("SMS", TipoDeAlta.ENTIDAD.cuerpo(form, geocodificador).get("tipoMedioDeContacto"));
        assertFalse(TipoDeAlta.ENTIDAD.datosFaltantes(form).containsKey("canalTelefonoEntidad"));
    }

    @Test
    void unCanalDelTelefonoQueNoEsSmsNiWhatsappSeRechaza() {
        RegistroForm form = RegistroFormTest.entidad();
        form.setCanalTelefonoEntidad("EMAIL");

        assertTrue(TipoDeAlta.ENTIDAD.datosFaltantes(form).containsKey("canalTelefonoEntidad"));
    }

    @Test
    void unaEntidadSinUbicarIgualSeDaDeAlta() {
        when(geocodificador.coordenadasDe(anyString(), any(), anyString(), anyString())).thenReturn(Optional.empty());

        Map<String, Object> cuerpo = TipoDeAlta.ENTIDAD.cuerpo(RegistroFormTest.entidad(), geocodificador);

        assertFalse(cuerpo.containsKey("latitud"));
    }
}
