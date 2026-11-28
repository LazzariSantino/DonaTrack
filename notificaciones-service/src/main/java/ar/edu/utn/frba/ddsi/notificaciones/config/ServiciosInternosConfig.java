package ar.edu.utn.frba.ddsi.notificaciones.config;

import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.common.seguridad.TokenDeServicioInterceptor;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class ServiciosInternosConfig {

    @Bean
    @LoadBalanced
    public RestTemplate restTemplateDeServicios(RestTemplateBuilder builder, JwtTokens jwtTokens) {
        return builder.requestFactory(() -> {
                    SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
                    fabrica.setConnectTimeout(Duration.ofSeconds(5));
                    fabrica.setReadTimeout(Duration.ofSeconds(30));
                    return fabrica;
                })
                .additionalInterceptors(new TokenDeServicioInterceptor(jwtTokens))
                .build();
    }
}
