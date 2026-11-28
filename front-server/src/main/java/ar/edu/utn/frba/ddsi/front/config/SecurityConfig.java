package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.common.limites.LimitadorDePedidos;
import ar.edu.utn.frba.ddsi.front.providers.CustomAuthProvider;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.CuentaDeGoogleService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import java.time.Duration;

@Configuration
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(HttpSecurity http, CustomAuthProvider provider) throws Exception {
        return http.getSharedObject(AuthenticationManagerBuilder.class)
                .authenticationProvider(provider)
                .build();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   ManejadorDeFallaDeLogin manejadorDeFalla,
                                                   EntradaSinSesion entradaSinSesion,
                                                   SesionService sesionService,
                                                   AuthApiService authApiService,
                                                   @Value("${donatrack.limites.ingresos-por-minuto}") int ingresosPorMinuto,
                                                   @Value("${donatrack.limites.altas-por-minuto}") int altasPorMinuto,
                                                   @Value("${donatrack.limites.paginas-por-minuto}") int paginasPorMinuto,
                                                   ObjectProvider<MeterRegistry> metricas,
                                                   ObjectProvider<ClientRegistrationRepository> registrosOAuth,
                                                   CuentaDeGoogleService cuentaDeGoogle) throws Exception {
        LimiteDePedidosFilter limite = new LimiteDePedidosFilter(
                new LimitadorDePedidos(ingresosPorMinuto, Duration.ofMinutes(1)),
                new LimitadorDePedidos(altasPorMinuto, Duration.ofMinutes(1)),
                new LimitadorDePedidos(paginasPorMinuto, Duration.ofMinutes(1)),
                metricas.getIfAvailable());
        http
                .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/registro", "/registro/sin-google", "/activar-cuenta", "/activar-cuenta/vincular", "/403", "/mapa", "/mapa/entidades/*", "/entidades", "/legales", "/error",
                                "/css/**", "/js/**", "/images/**", "/datos/**", "/vendor/**", "/subidas/**").permitAll()
                        // Actuator sólo existe en el puerto de gestión, que no se publica: el
                        // healthcheck de docker y Prometheus entran sin sesión, y nada más.
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/prometheus").permitAll()
                        .requestMatchers("/seguir/**", LimiteDePedidosFilter.VISTA).permitAll()
                        .requestMatchers("/entidad/**").hasRole("ENTIDAD")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/chofer", "/chofer/**").hasRole("CHOFER")
                        .requestMatchers("/mis-donaciones", "/seguimiento", "/seguimiento/**", "/incentivos",
                                "/notificaciones", "/perfil", "/perfil/**", "/mis-entidades").hasRole("DONANTE")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler((request, response, autenticacion) -> response.sendRedirect(
                                sesionService.tieneVariosPerfiles(request.getSession()) ? "/seleccionar-perfil" : "/panel"))
                        .failureHandler(manejadorDeFalla)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        // Revoca el refresh token en auth antes de invalidar la sesión.
                        .addLogoutHandler(new CierreDeSesionEnAuth(authApiService))
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                // Después del control de CSRF y antes del login: un intento de más no llega a auth.
                .addFilterBefore(limite, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entradaSinSesion)
                        .accessDeniedHandler(paginaSinPermiso())
                );
        if (registrosOAuth.getIfAvailable() != null) {
            IngresoConGoogle ingresoConGoogle = new IngresoConGoogle(authApiService, sesionService, cuentaDeGoogle);
            http.oauth2Login(oauth -> oauth
                    .loginPage("/login")
                    .successHandler(ingresoConGoogle)
                    .failureHandler(ingresoConGoogle));
        }
        return http.build();
    }

    private static AccessDeniedHandlerImpl paginaSinPermiso() {
        AccessDeniedHandlerImpl manejador = new AccessDeniedHandlerImpl();
        manejador.setErrorPage("/403");
        return manejador;
    }
}
