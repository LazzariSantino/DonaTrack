package ar.edu.utn.frba.ddsi.logistica.clients;

import ar.edu.utn.frba.ddsi.logistica.dto.externo.DonacionParaPlanificarDTO;
import ar.edu.utn.frba.ddsi.logistica.exceptions.IntegracionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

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

    public List<DonacionParaPlanificarDTO> obtenerDonacionesParaPlanificacion() {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/donaciones-service/donaciones/pendientes-planificacion")
                .build().toUri();
        return obtenerLista(uri, "donaciones pendientes de planificación");
    }

    public List<DonacionParaPlanificarDTO> obtenerDonacionesParaPlanificacion(Pageable pageable) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/donaciones-service/donaciones/pendientes-planificacion/pagina")
                .queryParam("page", pageable.getPageNumber())
                .queryParam("size", pageable.getPageSize())
                .build().toUri();
        return obtenerLista(uri, "página " + pageable.getPageNumber() + " de donaciones pendientes");
    }

    private List<DonacionParaPlanificarDTO> obtenerLista(URI uri, String contexto) {
        try {
            ResponseEntity<List<DonacionParaPlanificarDTO>> respuesta = restTemplate.exchange(
                    uri, HttpMethod.GET, null, new ParameterizedTypeReference<List<DonacionParaPlanificarDTO>>() {}
            );
            return respuesta.getBody() != null ? respuesta.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            throw fallo("obtener " + contexto, uri, e);
        }
    }

    public Long donanteDe(Long donacionId) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/donaciones-service/donaciones/{id}")
                .build(donacionId);
        try {
            Map<?, ?> donacion = restTemplate.getForObject(uri, Map.class);
            return donacion != null && donacion.get("donanteId") instanceof Number id ? id.longValue() : null;
        } catch (RestClientException e) {
            throw fallo("obtener el donante de la donacionId=" + donacionId, uri, e);
        }
    }

    private IntegracionException fallo(String contexto, URI uri, RestClientException e) {
        log.error("Falló la llamada a donaciones-service [{}] {}: {}", contexto, uri, e.getMessage());
        return new IntegracionException("donaciones-service no respondió correctamente al " + contexto
                + ": " + e.getMessage(), e);
    }
}
