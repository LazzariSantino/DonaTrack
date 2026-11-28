package ar.edu.utn.frba.ddsi.gateway.seguridad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.reactive.ReactorLoadBalancerExchangeFilterFunction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Configuration
@EnableWebFluxSecurity
public class AutenticacionEnElBorde {

    static final String[] RUTAS_PUBLICAS = {
            "/auth-service/auth/login",
            "/auth-service/auth/login/google",
            "/auth-service/auth/refresh",
            "/auth-service/auth/perfil",
            "/auth-service/auth/token-de-servicio",
            "/auth-service/.well-known/jwks.json",
            "/logistica-service/rutas/callback",
            "/actuator/health",
            "/actuator/health/**",
            "/actuator/prometheus"
    };

    @Bean
    public SecurityWebFilterChain cadenaDelBorde(ServerHttpSecurity http, ReactiveJwtDecoder decodificador) {
        ServerAuthenticationEntryPoint sinToken = (intercambio, error) -> responder(intercambio.getResponse(),
                HttpStatus.UNAUTHORIZED, "unauthorized", "Falta un token válido en el header Authorization");
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(rutas -> rutas
                        .pathMatchers(RUTAS_PUBLICAS).permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(recurso -> recurso
                        .jwt(jwt -> jwt.jwtDecoder(decodificador))
                        .authenticationEntryPoint(sinToken))
                .exceptionHandling(errores -> errores.authenticationEntryPoint(sinToken))
                .build();
    }

    @Bean
    public ReactiveJwtDecoder decodificador(ReactorLoadBalancerExchangeFilterFunction balanceo,
                                            @Value("${donatrack.auth.jwks-uri}") String clavesPublicas,
                                            @Value("${donatrack.auth.emisor}") String emisor) {
        NimbusReactiveJwtDecoder decodificador = NimbusReactiveJwtDecoder.withJwkSetUri(clavesPublicas)
                .webClient(WebClient.builder().filter(balanceo).build())
                .build();
        decodificador.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(emisor), soloTokensDeAcceso()));
        return decodificador;
    }

    private static OAuth2TokenValidator<Jwt> soloTokensDeAcceso() {
        return jwt -> "access".equals(jwt.getClaimAsString("tipo"))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "No es un token de acceso", null));
    }

    private static Mono<Void> responder(ServerHttpResponse respuesta, HttpStatus estado, String error, String mensaje) {
        respuesta.setStatusCode(estado);
        respuesta.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] cuerpo = ("{\"error\":\"" + error + "\",\"message\":\"" + mensaje + "\",\"timestamp\":\""
                + Instant.now() + "\"}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = respuesta.bufferFactory().wrap(cuerpo);
        return respuesta.writeWith(Mono.just(buffer));
    }
}
