package ar.edu.utn.frba.ddsi.logistica.config;

import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.net.http.HttpClient;
import java.time.Duration;

// Se arma con el RestTemplateBuilder de Spring para que cada llamada quede medida
// (http.client.requests) y propague el traceId al servicio que recibe el pedido.
@Configuration
public class RestTemplateConfig {

    @Bean
    @Primary
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder.requestFactory(() -> {
            HttpClient cliente = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();
            JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
            fabrica.setReadTimeout(Duration.ofSeconds(30));
            return new BufferingClientHttpRequestFactory(fabrica);
        }).build();
    }
}
