package ar.edu.utn.frba.ddsi.common.seguridad;

import ar.edu.utn.frba.ddsi.common.limites.LimitadorDePedidos;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

// Configuración de seguridad que comparten los servicios de aplicación. Se activa con
// @EnableSeguridadJwt en la clase principal de cada servicio.
//
// Qué hace:
//  - Exige un access token válido en todas las rutas, salvo /estado, el health de
//    actuator y las que el servicio declare en donatrack.seguridad.rutas-publicas.
//  - Deja los permisos finos (rol y dueño del dato) en @PreAuthorize sobre cada controller.
//  - Limita cuántos pedidos por minuto hace cada usuario (LimiteDeLaApiFilter).
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SeguridadJwtConfig {

    @Bean
    @LoadBalanced
    public RestTemplate restTemplateDeAuth(ObjectProvider<ObservationRegistry> observaciones) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(Duration.ofSeconds(5));
        RestTemplate restTemplate = new RestTemplate(fabrica);
        restTemplate.setObservationRegistry(observaciones.getIfAvailable(() -> ObservationRegistry.NOOP));
        return restTemplate;
    }

    @Bean
    public ClienteDeAuth clienteDeAuth(@Qualifier("restTemplateDeAuth") RestTemplate restTemplateDeAuth,
                                       @Value("${donatrack.auth.url:http://auth-service}") String urlAuth) {
        return new ClienteDeAuthHttp(restTemplateDeAuth, urlAuth);
    }

    @Bean
    public JwtTokens jwtTokens(@Value("${jwt.secret}") String secreto,
                               @Value("${spring.application.name}") String nombreServicio,
                               ClienteDeAuth clienteDeAuth) {
        return new JwtTokens(secreto, nombreServicio, clienteDeAuth);
    }

    @Bean("permisos")
    public Permisos permisos() {
        return new Permisos();
    }

    @Bean
    public SecurityFilterChain cadenaDeSeguridad(
            HttpSecurity http,
            JwtTokens jwtTokens,
            @Value("${donatrack.seguridad.rutas-publicas:}") String[] rutasPublicas,
            @Value("${donatrack.limites.api.pedidos-por-minuto:${LIMITE_API_POR_MINUTO:300}}") int pedidosPorMinuto,
            ObjectProvider<MeterRegistry> metricas) throws Exception {
        LimiteDeLaApiFilter limite = new LimiteDeLaApiFilter(
                new LimitadorDePedidos(pedidosPorMinuto, Duration.ofMinutes(1)), metricas.getIfAvailable());
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> {
                    // Prometheus lee las métricas sin token. /actuator no se publica hacia afuera:
                    // sólo se llega desde la red interna de los servicios.
                    rutas.requestMatchers("/estado", "/actuator/health", "/actuator/health/**",
                            "/actuator/prometheus").permitAll();
                    if (rutasPublicas.length > 0) {
                        rutas.requestMatchers(rutasPublicas).permitAll();
                    }
                    rutas.anyRequest().authenticated();
                })
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokens), UsernamePasswordAuthenticationFilter.class)
                // Después del JWT, para contar por usuario, y antes de autorizar.
                .addFilterAfter(limite, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((request, response, e) -> responder(response,
                                401, "unauthorized", "Falta un token válido en el header Authorization"))
                        .accessDeniedHandler((request, response, e) -> responder(response,
                                403, "forbidden", "No tenés permisos para realizar esta operación")));
        return http.build();
    }

    // Mismo formato que el ErrorResponse de los servicios: error, message y timestamp.
    private void responder(jakarta.servlet.http.HttpServletResponse response,
                           int estado, String error, String mensaje) throws java.io.IOException {
        response.setStatus(estado);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"error\":\"" + error + "\",\"message\":\"" + mensaje
                + "\",\"timestamp\":\"" + Instant.now() + "\"}");
    }
}
