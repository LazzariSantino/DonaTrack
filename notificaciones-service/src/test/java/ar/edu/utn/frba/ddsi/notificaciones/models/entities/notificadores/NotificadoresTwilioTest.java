package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoSMS;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoWhatsApp;
import ar.edu.utn.frba.ddsi.notificaciones.config.TwilioConfig;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class NotificadoresTwilioTest {

    private static final String URL_TWILIO = "https://api.twilio.com/2010-04-01/Accounts/AC123/Messages.json";

    private final RestTemplate restTemplate = new RestTemplate();
    private final MockRestServiceServer twilio = MockRestServiceServer.bindTo(restTemplate).build();
    private final TwilioConfig config = new TwilioConfig();
    private final ClienteTwilio cliente = new ClienteTwilio(config, restTemplate);
    private final Notificacion aviso = new Notificacion("Tu donación llegó", "+541155551234", "WHATSAPP",
            1L, "DONANTE", MotivoNotificacion.ENTREGA_EXITOSA);

    NotificadoresTwilioTest() {
        config.setAccountSid("AC123");
        config.setAuthToken("token");
    }

    private static String basic() {
        return "Basic " + HttpHeaders.encodeBasicAuth("AC123", "token", StandardCharsets.UTF_8);
    }

    @Test
    void elWhatsAppAgregaElCanalAunqueElOrigenNoLoTraiga() {
        config.setWhatsappFrom("+14155238886");
        twilio.expect(requestTo(URL_TWILIO))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, basic()))
                .andExpect(content().formDataContains(Map.of(
                        "From", "whatsapp:+14155238886",
                        "To", "whatsapp:+541155551234",
                        "Body", "Tu donación llegó")))
                .andRespond(withStatus(HttpStatus.CREATED));

        new NotificadorWhatsApp(config, cliente).notificar(aviso, new ContactoWhatsApp("+54 11 5555-1234"));

        twilio.verify();
    }

    @Test
    void elWhatsAppNoDuplicaElCanalSiElOrigenYaLoTrae() {
        config.setWhatsappFrom("whatsapp:+14155238886");
        twilio.expect(requestTo(URL_TWILIO))
                .andExpect(content().formDataContains(Map.of("From", "whatsapp:+14155238886")))
                .andRespond(withStatus(HttpStatus.CREATED));

        new NotificadorWhatsApp(config, cliente).notificar(aviso, new ContactoWhatsApp("+541155551234"));

        twilio.verify();
    }

    @Test
    void elSmsSaleDesdeSuPropioNumero() {
        config.setSmsFrom("+15005550006");
        twilio.expect(requestTo(URL_TWILIO))
                .andExpect(content().formDataContains(Map.of("From", "+15005550006", "To", "+541155551234")))
                .andRespond(withStatus(HttpStatus.CREATED));

        new NotificadorSMS(config, cliente).notificar(aviso, new ContactoSMS("+541155551234"));

        twilio.verify();
    }

    @Test
    void unNumeroDeDestinoInvalidoEsCulpaDelDestinatario() {
        assertTrue(ClienteTwilio.esFallaDelDestinatario(rechazo(400, 21211)));
        assertTrue(ClienteTwilio.esFallaDelDestinatario(rechazo(400, 21608)));
    }

    @Test
    void unOrigenMalCargadoOUnaCuentaEquivocadaSonFallasDelCanal() {
        assertFalse(ClienteTwilio.esFallaDelDestinatario(rechazo(400, 21212)));
        assertFalse(ClienteTwilio.esFallaDelDestinatario(rechazo(400, 63007)));
        assertFalse(ClienteTwilio.esFallaDelDestinatario(rechazo(401, 20003)));
        assertFalse(ClienteTwilio.esFallaDelDestinatario(rechazo(404, 20404)));
    }

    @Test
    void enModoSimuladoNoSeLlamaATwilioAunqueNoHayaCredenciales() {
        config.setAccountSid("");
        config.setSimulado(true);
        config.setWhatsappFrom("whatsapp:+14155238886");

        new NotificadorWhatsApp(config, cliente).notificar(aviso, new ContactoWhatsApp("+541155551234"));

        twilio.verify();
    }

    @Test
    void sinCredencialesNoSeLlamaATwilio() {
        config.setAuthToken("");
        config.setWhatsappFrom("whatsapp:+14155238886");

        assertThrows(IllegalStateException.class,
                () -> new NotificadorWhatsApp(config, cliente).notificar(aviso, new ContactoWhatsApp("+541155551234")));
        twilio.verify();
    }

    private HttpClientErrorException rechazo(int estado, int codigo) {
        twilio.reset();
        twilio.expect(requestTo(URL_TWILIO)).andRespond(withStatus(HttpStatus.valueOf(estado))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"code\": " + codigo + ", \"message\": \"rechazado\", \"status\": " + estado + "}"));
        config.setSmsFrom("+15005550006");
        return assertThrows(HttpClientErrorException.class,
                () -> new NotificadorSMS(config, cliente).notificar(aviso, new ContactoSMS("+541155551234")));
    }
}
