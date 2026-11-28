package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import ar.edu.utn.frba.ddsi.front.dto.registro.Disponibilidad;
import ar.edu.utn.frba.ddsi.front.dto.registro.RegistroForm;
import ar.edu.utn.frba.ddsi.front.dto.registro.TipoDeAlta;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class RegistroService {
    private static final Logger log = LoggerFactory.getLogger(RegistroService.class);
    private static final Duration ESPERA = Duration.ofSeconds(15);

    private final WebClient webClient;
    private final String donacionesUrl;
    private final String authUrl;
    private final GeocodificadorService geocodificador;
    private final JwtTokens jwtTokens;

    public RegistroService(@Value("${gateway.url}") String donacionesUrl,
                           @Value("${gateway.url}") String authUrl,
                           GeocodificadorService geocodificador, JwtTokens jwtTokens,
                           WebClient.Builder webClientBuilder) {
        this.geocodificador = geocodificador;
        this.jwtTokens = jwtTokens;
        this.webClient = webClientBuilder.build();
        this.donacionesUrl = donacionesUrl + "/donaciones-service";
        this.authUrl = authUrl + "/auth-service";
    }

    public Disponibilidad disponibilidad(RegistroForm form) {
        URI uri = UriComponentsBuilder.fromUriString(authUrl + "/usuarios/disponibilidad")
                .queryParam("nombreDeUsuario", "{usuario}")
                .queryParam("email", "{email}")
                .encode()
                .buildAndExpand(form.getUsuario(), form.getEmail())
                .toUri();
        return webClient.get().uri(uri)
                .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio())
                .retrieve()
                .bodyToMono(Disponibilidad.class)
                .block(ESPERA);
    }

    public void registrar(RegistroForm form) {
        this.registrar(form, null);
    }

    public void registrar(RegistroForm form, String idTokenDeGoogle) {
        Long personaId = this.registrarPersona(form);
        Map<String, Object> cuenta = new HashMap<>(Map.of(
                "nombreDeUsuario", form.getUsuario(),
                "email", form.getEmail(),
                "contrasenia", form.getPassword(),
                "rol", form.tipoDeAlta().rolDelUsuario(),
                "personaId", personaId));
        if (idTokenDeGoogle != null) {
            cuenta.put("idTokenDeGoogle", idTokenDeGoogle);
        }
        this.siFallaDeshacer(form, personaId, () -> this.postear(authUrl + "/usuarios", cuenta));
    }

    public void sumarPerfil(RegistroForm form, String nombreDeUsuario) {
        Long personaId = this.registrarPersona(form);
        this.siFallaDeshacer(form, personaId, () -> this.postear(authUrl + "/usuarios/perfiles", Map.of(
                "nombreDeUsuario", nombreDeUsuario,
                "rol", form.tipoDeAlta().rolDelUsuario(),
                "personaId", personaId)));
    }

    public Optional<JwtTokens.Invitacion> invitacion(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(jwtTokens.leerInvitacion(token));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public void activarCuenta(RegistroForm form, Long donanteId) {
        this.postear(authUrl + "/usuarios", Map.of(
                "nombreDeUsuario", form.getUsuario(),
                "email", form.getEmail(),
                "contrasenia", form.getPassword(),
                "rol", Roles.DONANTE,
                "personaId", donanteId));
    }

    public void vincularDonante(String nombreDeUsuario, String email, Long donanteId) {
        this.postear(authUrl + "/usuarios/perfiles", Map.of(
                "nombreDeUsuario", nombreDeUsuario,
                "rol", Roles.DONANTE,
                "personaId", donanteId,
                "email", email));
    }

    public Long registrarPersona(RegistroForm form) {
        TipoDeAlta alta = form.tipoDeAlta();
        return this.idDeLaRespuesta(this.postear(donacionesUrl + alta.recurso(), alta.cuerpo(form, geocodificador)));
    }

    private void siFallaDeshacer(RegistroForm form, Long personaId, Runnable vincularCuenta) {
        try {
            vincularCuenta.run();
        } catch (RuntimeException e) {
            this.deshacer(form.tipoDeAlta(), personaId);
            throw e;
        }
    }

    private void deshacer(TipoDeAlta alta, Long personaId) {
        try {
            webClient.delete().uri(URI.create(donacionesUrl + alta.recurso() + "/" + personaId + "/alta-incompleta"))
                    .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio())
                    .retrieve()
                    .toBodilessEntity()
                    .block(ESPERA);
        } catch (RuntimeException e) {
            log.error("Quedó dada de alta en donaciones-service la persona {}{} sin cuenta asociada",
                    alta.recurso(), personaId, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> postear(String url, Object cuerpo) {
        try {
            return (Map<String, Object>) webClient.post().uri(url)
                    .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio())
                    .bodyValue(cuerpo)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(ESPERA);
        } catch (WebClientResponseException e) {
            if (RechazoDelServicioException.esRechazo(e)) {
                throw RechazoDelServicioException.de(e);
            }
            throw e;
        }
    }

    private Long idDeLaRespuesta(Map<String, Object> respuesta) {
        Object id = respuesta == null ? null : respuesta.get("id");
        if (id == null) {
            throw new IllegalStateException("El servicio no devolvió el id de la persona creada");
        }
        return Long.valueOf(id.toString());
    }
}
