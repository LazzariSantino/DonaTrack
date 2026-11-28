package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.notificaciones.config.BrevoConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.HtmlUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ClienteBrevo {
    private static final Logger log = LoggerFactory.getLogger(ClienteBrevo.class);
    private static final Pattern CON_NOMBRE = Pattern.compile("^\\s*\"?([^\"<]*?)\"?\\s*<([^>]+)>\\s*$");

    private final BrevoConfig brevoConfig;
    private final RestTemplate restTemplate;

    public ClienteBrevo(BrevoConfig brevoConfig, RestTemplate restTemplate) {
        this.brevoConfig = brevoConfig;
        this.restTemplate = restTemplate;
    }

    static boolean esFallaDelDestinatario(RuntimeException error) {
        if (!(error instanceof HttpClientErrorException rechazo) || rechazo.getStatusCode().value() != 400) {
            return false;
        }
        String detalle = rechazo.getResponseBodyAsString().toLowerCase(Locale.ROOT);
        return detalle.contains("invalid_parameter") && detalle.contains("email") && !detalle.contains("sender");
    }

    public void enviar(String remitente, String destinatario, String asunto, String texto) {
        if (brevoConfig.simulaElEnvioA(destinatario)) {
            log.info("Envío simulado por Brevo a {}: {}", destinatario, asunto);
            log.debug("Mensaje simulado: {}", texto);
            return;
        }
        if (!brevoConfig.estaConfigurado()) {
            throw new IllegalStateException("El correo no está configurado (BREVO_API_KEY)");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sender", remitente(remitente));
        body.put("to", List.of(Map.of("email", destinatario)));
        body.put("subject", asunto);
        body.put("textContent", texto);
        body.put("htmlContent", "<html><body><p>" + HtmlUtils.htmlEscape(texto, "UTF-8").replace("\n", "<br>") + "</p></body></html>");

        HttpHeaders headers = new HttpHeaders();
        headers.set("api-key", brevoConfig.getApiKey());
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        restTemplate.postForEntity(brevoConfig.getApiUrl(), new HttpEntity<>(body, headers), String.class);
    }

    private static Map<String, String> remitente(String valor) {
        String nombre = null;
        String email = valor == null ? "" : valor.trim();
        Matcher conNombre = CON_NOMBRE.matcher(email);
        if (conNombre.matches()) {
            nombre = conNombre.group(1).trim();
            email = conNombre.group(2).trim();
        }
        if (!ContactoEmail.esValido(email)) {
            throw new IllegalStateException("El remitente (MAIL_FROM) no es una dirección válida: " + valor);
        }

        Map<String, String> sender = new LinkedHashMap<>();
        sender.put("email", email);
        if (StringUtils.hasText(nombre)) {
            sender.put("name", nombre);
        }
        return sender;
    }
}
