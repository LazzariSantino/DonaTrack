package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.notificaciones.config.TwilioConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Twilio manda WhatsApp y SMS con la misma API y las mismas credenciales: lo único que
// cambia es el número de origen y que WhatsApp lleva el prefijo del canal.
@Component
public class ClienteTwilio {
    private static final Logger log = LoggerFactory.getLogger(ClienteTwilio.class);
    private static final Pattern CODIGO_DE_ERROR = Pattern.compile("\"code\"\\s*:\\s*(\\d+)");
    private static final Set<Integer> ERRORES_DEL_DESTINATARIO = Set.of(21211, 21214, 21608, 21610, 21612, 21614);

    private final TwilioConfig twilioConfig;
    private final RestTemplate restTemplate;

    public ClienteTwilio(TwilioConfig twilioConfig, RestTemplate restTemplate) {
        this.twilioConfig = twilioConfig;
        this.restTemplate = restTemplate;
    }

    // Sin credenciales no hay envío: el servicio registra la notificación como fallida con
    // este motivo y sigue con las demás.
    static boolean esFallaDelDestinatario(RuntimeException error) {
        if (error instanceof IllegalArgumentException) {
            return true;
        }
        if (!(error instanceof HttpClientErrorException rechazo) || rechazo.getStatusCode().value() != 400) {
            return false;
        }
        Matcher codigo = CODIGO_DE_ERROR.matcher(rechazo.getResponseBodyAsString());
        return codigo.find() && ERRORES_DEL_DESTINATARIO.contains(Integer.parseInt(codigo.group(1)));
    }

    void enviar(String desde, String hacia, String mensaje) {
        if (twilioConfig.isSimulado()) {
            log.info("Envío simulado por Twilio a {}", hacia);
            log.debug("Mensaje simulado: {}", mensaje);
            return;
        }
        if (!StringUtils.hasText(twilioConfig.getAccountSid()) || !StringUtils.hasText(twilioConfig.getAuthToken())) {
            throw new IllegalStateException("Twilio no está configurado (TWILIO_ACCOUNT_SID / TWILIO_AUTH_TOKEN)");
        }

        String apiUrl = twilioConfig.getApiUrl().replace("{accountSid}", twilioConfig.getAccountSid());

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("To", hacia);
        body.add("From", desde);
        body.add("Body", mensaje);

        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(twilioConfig.getAccountSid(), twilioConfig.getAuthToken());
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        ResponseEntity<String> response = restTemplate.postForEntity(apiUrl, new HttpEntity<>(body, headers), String.class);

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Código de error HTTP de proveedor Twilio: " + response.getStatusCode());
        }
    }
}
