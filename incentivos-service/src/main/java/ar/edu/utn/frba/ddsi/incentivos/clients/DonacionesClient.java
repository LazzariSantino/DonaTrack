package ar.edu.utn.frba.ddsi.incentivos.clients;

import ar.edu.utn.frba.ddsi.incentivos.dto.donante.DonanteSyncDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Component
public class DonacionesClient {
    private static final Logger log = LoggerFactory.getLogger(DonacionesClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public DonacionesClient(@Qualifier("restTemplateDeServicios") RestTemplate restTemplate,
                            @Value("${donaciones.service.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public List<DonanteSyncDTO> donantesDesde(LocalDateTime desde) {
        String url = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/donaciones-service/donantes/sincronizacion")
                .queryParam("desde", desde.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                .toUriString();
        try {
            ResponseEntity<List<DonanteSyncDTO>> respuesta = restTemplate.exchange(
                    url, HttpMethod.GET, null, new ParameterizedTypeReference<List<DonanteSyncDTO>>() {}
            );
            return respuesta.getBody() != null ? respuesta.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            log.error("No se pudo obtener los donantes de donaciones-service desde {}", desde, e);
            return Collections.emptyList();
        }
    }
}
