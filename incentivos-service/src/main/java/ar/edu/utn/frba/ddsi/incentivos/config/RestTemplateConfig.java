package ar.edu.utn.frba.ddsi.incentivos.config;

import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

// Se arma con el RestTemplateBuilder de Spring para que cada llamada quede medida
// (http.client.requests) y propague el traceId al servicio que recibe el pedido.
@Configuration
public class RestTemplateConfig {

    @Bean
    @Primary
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder.requestFactory(() -> {
            SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
            fabrica.setConnectTimeout(Duration.ofSeconds(5));
            fabrica.setReadTimeout(Duration.ofSeconds(30));
            return fabrica;
        }).build();
    }
}
