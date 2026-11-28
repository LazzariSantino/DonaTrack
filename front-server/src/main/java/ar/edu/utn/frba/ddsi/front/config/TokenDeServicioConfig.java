package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuthHttp;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class TokenDeServicioConfig {

    @Bean
    public JwtTokens jwtTokens(@Value("${jwt.secret}") String secreto,
                               @Value("${spring.application.name}") String nombreServicio,
                               @Value("${gateway.url}") String gatewayUrl,
                               ObjectProvider<ObservationRegistry> observaciones) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(Duration.ofSeconds(5));
        RestTemplate restTemplate = new RestTemplate(fabrica);
        restTemplate.setObservationRegistry(observaciones.getIfAvailable(() -> ObservationRegistry.NOOP));
        return new JwtTokens(secreto, nombreServicio, new ClienteDeAuthHttp(restTemplate, gatewayUrl));
    }
}
