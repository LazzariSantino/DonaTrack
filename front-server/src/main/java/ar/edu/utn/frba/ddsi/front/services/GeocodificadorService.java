package ar.edu.utn.frba.ddsi.front.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class GeocodificadorService {
    private static final Logger log = LoggerFactory.getLogger(GeocodificadorService.class);
    private static final Duration ESPERA = Duration.ofSeconds(10);
    private static final ParameterizedTypeReference<List<Map<String, Object>>> RESULTADOS = new ParameterizedTypeReference<>() {
    };

    private final WebClient webClient;
    private final String baseUrl;
    private final String identificacion;

    public GeocodificadorService(@Value("${geocodificador.url}") String baseUrl,
                                 @Value("${geocodificador.identificacion}") String identificacion,
                                 WebClient.Builder webClientBuilder) {
        this.baseUrl = baseUrl;
        this.identificacion = identificacion;
        this.webClient = webClientBuilder.build();
    }

    public Optional<Coordenadas> coordenadasDe(String calle, Integer altura, String localidad, String provincia) {
        String consulta = String.join(", ",
                ((calle == null ? "" : calle) + " " + (altura == null ? "" : altura)).trim(),
                localidad == null ? "" : localidad,
                provincia == null ? "" : provincia,
                "Argentina");
        try {
            List<Map<String, Object>> resultados = webClient.get()
                    .uri(UriComponentsBuilder.fromUriString(baseUrl + "/search")
                            .queryParam("q", consulta)
                            .queryParam("format", "json")
                            .queryParam("limit", 1)
                            .queryParam("countrycodes", "ar")
                            .encode().build().toUri())
                    .header("User-Agent", identificacion)
                    .retrieve()
                    .bodyToMono(RESULTADOS)
                    .block(ESPERA);

            if (resultados == null || resultados.isEmpty()) {
                log.warn("No se pudo ubicar en el mapa la dirección: {}", consulta);
                return Optional.empty();
            }
            Map<String, Object> primero = resultados.getFirst();
            return Optional.of(new Coordenadas(
                    Double.parseDouble(primero.get("lat").toString()),
                    Double.parseDouble(primero.get("lon").toString())));
        } catch (RuntimeException e) {
            log.warn("El geocodificador no respondió para '{}': {}", consulta, e.getMessage());
            return Optional.empty();
        }
    }

    public record Coordenadas(double latitud, double longitud) {
    }
}
