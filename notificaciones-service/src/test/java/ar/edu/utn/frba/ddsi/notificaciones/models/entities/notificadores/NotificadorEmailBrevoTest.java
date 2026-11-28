package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.notificaciones.config.BrevoConfig;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class NotificadorEmailBrevoTest {

    private static final String URL_BREVO = "https://api.brevo.com/v3/smtp/email";

    private final RestTemplate restTemplate = new RestTemplate();
    private final MockRestServiceServer brevo = MockRestServiceServer.bindTo(restTemplate).build();
    private final Notificacion aviso = new Notificacion("Hola <Ana>\nTu donación llegó.", "ana@example.com", "EMAIL",
            1L, "DONANTE", MotivoNotificacion.ENTREGA_EXITOSA);

    private NotificadorEmail notificador(String apiKey, String remitente) {
        BrevoConfig config = new BrevoConfig();
        config.setApiKey(apiKey);
        return new NotificadorEmail(new ClienteBrevo(config, restTemplate), remitente);
    }

    @Test
    void elMailSalePorLaApiDeBrevo() {
        brevo.expect(requestTo(URL_BREVO))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "xkeysib-prueba"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.sender.email").value("avisos@donatrack.org.ar"))
                .andExpect(jsonPath("$.sender.name").value("DonaTrack"))
                .andExpect(jsonPath("$.to[0].email").value("ana@example.com"))
                .andExpect(jsonPath("$.subject").value(MotivoNotificacion.ENTREGA_EXITOSA.asunto()))
                .andExpect(jsonPath("$.textContent").value("Hola <Ana>\nTu donación llegó."))
                .andExpect(jsonPath("$.htmlContent").value("<html><body><p>Hola &lt;Ana&gt;<br>Tu donación llegó.</p></body></html>"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"messageId\":\"<1@relay>\"}"));

        notificador("xkeysib-prueba", "DonaTrack <avisos@donatrack.org.ar>")
                .notificar(aviso, new ContactoEmail("ana@example.com"));

        brevo.verify();
    }

    @Test
    void enModoSimuladoNoSeLlamaABrevoAunqueNoHayaClave() {
        BrevoConfig config = new BrevoConfig();
        config.setSimulado(true);

        new NotificadorEmail(new ClienteBrevo(config, restTemplate), "avisos@donatrack.org.ar")
                .notificar(aviso, new ContactoEmail("ana@example.com"));

        brevo.verify();
    }

    @Test
    void conListaDeCorreosRealesSoloSalenLosQueEstanEnElla() {
        BrevoConfig config = new BrevoConfig();
        config.setApiKey("xkeysib-prueba");
        config.setCorreosReales(java.util.List.of("tmuller@frba.utn.edu.ar", " Equipo@Example.com "));
        NotificadorEmail notificador = new NotificadorEmail(new ClienteBrevo(config, restTemplate), "avisos@donatrack.org.ar");
        brevo.expect(requestTo(URL_BREVO))
                .andExpect(jsonPath("$.to[0].email").value("equipo@example.com"))
                .andRespond(withSuccess());

        notificador.notificar(aviso, new ContactoEmail("donante.del.padron@gmail.com"));
        notificador.notificar(aviso, new ContactoEmail("equipo@example.com"));

        brevo.verify();
    }

    @Test
    void sinListaDeCorreosRealesSalenTodos() {
        BrevoConfig config = new BrevoConfig();
        config.setApiKey("xkeysib-prueba");
        config.setCorreosReales(java.util.List.of());
        brevo.expect(requestTo(URL_BREVO))
                .andExpect(jsonPath("$.to[0].email").value("ana@example.com"))
                .andRespond(withSuccess());

        new NotificadorEmail(new ClienteBrevo(config, restTemplate), "avisos@donatrack.org.ar")
                .notificar(aviso, new ContactoEmail("ana@example.com"));

        brevo.verify();
    }

    @Test
    void unRemitenteSinNombreSeMandaSoloConLaDireccion() {
        brevo.expect(requestTo(URL_BREVO))
                .andExpect(jsonPath("$.sender.email").value("avisos@donatrack.org.ar"))
                .andExpect(jsonPath("$.sender.name").doesNotExist())
                .andRespond(withSuccess());

        notificador("xkeysib-prueba", "avisos@donatrack.org.ar").notificar(aviso, new ContactoEmail("ana@example.com"));

        brevo.verify();
    }

    @Test
    void sinLaClaveNoSeLlamaABrevoYNoEsCulpaDelDestinatario() {
        NotificadorEmail email = notificador("", "avisos@donatrack.org.ar");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> email.notificar(aviso, new ContactoEmail("ana@example.com")));

        assertTrue(error.getMessage().contains("BREVO_API_KEY"));
        assertFalse(email.esFallaDelDestinatario(error));
        brevo.verify();
    }

    @Test
    void unRemitenteMalCargadoEsUnErrorDeConfiguracion() {
        NotificadorEmail email = notificador("xkeysib-prueba", "DonaTrack <sin arroba>");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> email.notificar(aviso, new ContactoEmail("ana@example.com")));

        assertFalse(email.esFallaDelDestinatario(error));
        brevo.verify();
    }

    @Test
    void unaDireccionDeDestinoRechazadaEsCulpaDelDestinatario() {
        assertTrue(notificador("xkeysib-prueba", "avisos@donatrack.org.ar").esFallaDelDestinatario(
                rechazo(HttpStatus.BAD_REQUEST, "{\"code\":\"invalid_parameter\",\"message\":\"email is not valid in to\"}")));
    }

    @Test
    void unaClaveInvalidaOUnRemitenteNoVerificadoSonFallasDelCanal() {
        NotificadorEmail email = notificador("xkeysib-prueba", "avisos@donatrack.org.ar");

        assertFalse(email.esFallaDelDestinatario(
                rechazo(HttpStatus.UNAUTHORIZED, "{\"code\":\"unauthorized\",\"message\":\"Key not found\"}")));
        assertFalse(email.esFallaDelDestinatario(
                rechazo(HttpStatus.BAD_REQUEST, "{\"code\":\"invalid_parameter\",\"message\":\"Sender email is not valid\"}")));
    }

    private HttpClientErrorException rechazo(HttpStatus estado, String cuerpo) {
        brevo.reset();
        brevo.expect(requestTo(URL_BREVO)).andRespond(withStatus(estado).contentType(MediaType.APPLICATION_JSON).body(cuerpo));
        return assertThrows(HttpClientErrorException.class,
                () -> notificador("xkeysib-prueba", "avisos@donatrack.org.ar").notificar(aviso, new ContactoEmail("ana@example.com")));
    }
}
