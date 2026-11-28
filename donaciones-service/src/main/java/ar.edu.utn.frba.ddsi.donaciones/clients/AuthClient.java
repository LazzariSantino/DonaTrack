package ar.edu.utn.frba.ddsi.donaciones.clients;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class AuthClient {
    private static final Logger log = LoggerFactory.getLogger(AuthClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public AuthClient(@Qualifier("restTemplateDeServicios") RestTemplate restTemplate,
                      @Value("${auth.service.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public boolean tieneCuenta(String email) {
        String url = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/auth-service/usuarios/disponibilidad")
                .queryParam("email", email)
                .toUriString();
        try {
            Disponibilidad disponibilidad = restTemplate.getForObject(url, Disponibilidad.class);
            return disponibilidad != null && !disponibilidad.emailLibre();
        } catch (RestClientException e) {
            log.warn("No se pudo consultar en auth-service si {} tiene cuenta: {}", email, e.getMessage());
            return false;
        }
    }

    record Disponibilidad(boolean nombreDeUsuarioLibre, boolean emailLibre) {
    }
}
