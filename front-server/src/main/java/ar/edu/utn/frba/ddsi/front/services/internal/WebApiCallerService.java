package ar.edu.utn.frba.ddsi.front.services.internal;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.ResolvableType;
import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import ar.edu.utn.frba.ddsi.front.dto.graphql.RespuestaGraphQl;
import ar.edu.utn.frba.ddsi.front.exceptions.AccesoDenegadoException;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.exceptions.SesionVencidaException;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class WebApiCallerService {
    private static final Duration ESPERA = Duration.ofSeconds(15);
    private static final Duration ESPERA_DE_IMPORTACION = Duration.ofMinutes(5);
    private static final int RESPUESTA_MAXIMA = 16 * 1024 * 1024;

    private final WebClient webClient;
    private final AuthApiService authApiService;
    private final SesionService sesionService;
    private final JwtTokens jwtTokens;

    // El WebClient.Builder de Spring deja cada llamada medida (http.client.requests) y
    // propaga el traceId a los servicios.
    public WebApiCallerService(AuthApiService authApiService, SesionService sesionService, JwtTokens jwtTokens,
                               WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(RESPUESTA_MAXIMA))
                .build();
        this.authApiService = authApiService;
        this.sesionService = sesionService;
        this.jwtTokens = jwtTokens;
    }

    public <T> T get(String url, Class<T> tipo) {
        return this.get(url, tipo, ESPERA);
    }

    // Para lo secundario de una página (por ejemplo, la campana del encabezado): si el
    // servicio no contesta rápido, conviene mostrar la página sin ese dato.
    public <T> T get(String url, Class<T> tipo, Duration espera) {
        return this.conReintento(token -> webClient.get().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .retrieve().bodyToMono(tipo).block(espera));
    }

    public <T> List<T> getLista(String url, Class<T> tipo) {
        return this.conReintento(token -> webClient.get().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .retrieve().bodyToFlux(tipo).collectList().block(ESPERA));
    }

    public <T> Pagina<T> getPagina(String url, Class<T> tipo) {
        return this.conReintento(token -> webClient.get().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .retrieve().bodyToMono(paginaDe(tipo)).block(ESPERA));
    }

    public <T> Pagina<T> getPaginaConTokenDelFront(String url, Class<T> tipo) {
        try {
            return webClient.get().uri(URI.create(url))
                    .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio())
                    .retrieve().bodyToMono(paginaDe(tipo)).block(ESPERA);
        } catch (Exception e) {
            throw new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", e);
        }
    }

    // Consulta GraphQL: POST con la consulta y sus variables. Devuelve el campo pedido de
    // "data"; si el servicio informa errores, el primero se convierte en excepción.
    public <T> T consultarGraphQl(String url, String consulta, Map<String, Object> variables, String campo,
                                  ResolvableType tipo) {
        ParameterizedTypeReference<RespuestaGraphQl<T>> respuestaDe = ParameterizedTypeReference.forType(
                ResolvableType.forClassWithGenerics(RespuestaGraphQl.class, tipo).getType());
        RespuestaGraphQl<T> respuesta = this.conReintento(token -> webClient.post().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("query", consulta, "variables", variables))
                .retrieve().bodyToMono(respuestaDe).block(ESPERA));
        if (respuesta == null) {
            throw new ServicioNoDisponibleException("El servicio no respondió la consulta", null);
        }
        if (respuesta.tieneErrores()) {
            RespuestaGraphQl.ErrorGraphQl error = respuesta.errors().getFirst();
            if ("BAD_REQUEST".equals(error.clasificacion())) {
                throw new RechazoDelServicioException(error.message(), null);
            }
            throw new ServicioNoDisponibleException("La consulta falló: " + error.message(), null);
        }
        return respuesta.data().get(campo);
    }

    private static <T> ParameterizedTypeReference<Pagina<T>> paginaDe(Class<T> tipo) {
        return ParameterizedTypeReference.forType(ResolvableType.forClassWithGenerics(Pagina.class, tipo).getType());
    }

    public <T> T post(String url, Object cuerpo, Class<T> tipo) {
        if (cuerpo == null) {
            return this.post(url, tipo);
        }
        return this.conReintento(token -> webClient.post().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .bodyValue(cuerpo)
                .retrieve().bodyToMono(tipo).block(ESPERA));
    }

    public <T> T post(String url, Class<T> tipo) {
        return this.conReintento(token -> webClient.post().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .retrieve().bodyToMono(tipo).block(ESPERA));
    }

    public <T> T postMultipart(String url, MultiValueMap<String, HttpEntity<?>> partes, Class<T> tipo) {
        return this.conReintento(token -> webClient.post().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(partes))
                .retrieve().bodyToMono(tipo).block(ESPERA_DE_IMPORTACION));
    }

    public <T> T put(String url, Object cuerpo, Class<T> tipo) {
        if (cuerpo == null) {
            return this.put(url, tipo);
        }
        return this.conReintento(token -> webClient.put().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .bodyValue(cuerpo)
                .retrieve().bodyToMono(tipo).block(ESPERA));
    }

    public <T> T put(String url, Class<T> tipo) {
        return this.conReintento(token -> webClient.put().uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .retrieve().bodyToMono(tipo).block(ESPERA));
    }

    public void delete(String url) {
        this.conReintento(token -> {
            webClient.delete().uri(URI.create(url))
                    .header("Authorization", "Bearer " + token)
                    .retrieve().bodyToMono(Void.class).block(ESPERA);
            return null;
        });
    }

    public <T> T getConTokenDelFront(String url, Class<T> tipo) {
        try {
            return webClient.get().uri(URI.create(url))
                    .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio())
                    .retrieve().bodyToMono(tipo).block(ESPERA);
        } catch (WebClientResponseException.NotFound e) {
            throw new RecursoNoEncontradoException("No encontramos lo que buscabas");
        } catch (Exception e) {
            throw new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", e);
        }
    }

    public <T> List<T> getListaConTokenDelFront(String url, Class<T> tipo) {
        try {
            return webClient.get().uri(URI.create(url))
                    .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio())
                    .retrieve().bodyToFlux(tipo).collectList().block(ESPERA);
        } catch (Exception e) {
            throw new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", e);
        }
    }

    private <T> T conReintento(LlamadaAlApi<T> llamada) {
        HttpSession sesion = this.sesionActual();
        String accessToken = (String) sesion.getAttribute(SesionService.ACCESS_TOKEN);
        if (accessToken == null) {
            throw new SesionVencidaException("No hay una sesión activa", null);
        }

        try {
            return llamada.ejecutar(accessToken);
        } catch (WebClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                return this.reintentarConTokenNuevo(llamada, sesion);
            }
            throw this.traducir(e);
        } catch (Exception e) {
            throw new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", e);
        }
    }

    private <T> T reintentarConTokenNuevo(LlamadaAlApi<T> llamada, HttpSession sesion) {
        String refreshToken = (String) sesion.getAttribute(SesionService.REFRESH_TOKEN);
        if (refreshToken == null) {
            throw new SesionVencidaException("La sesión venció", null);
        }
        TokenResponse tokens;
        try {
            tokens = authApiService.refresh(refreshToken, sesionService.rolActivo(sesion));
        } catch (Exception e) {
            throw new SesionVencidaException("La sesión venció y no se pudo renovar", e);
        }
        sesion.setAttribute(SesionService.ACCESS_TOKEN, tokens.accessToken());
        sesion.setAttribute(SesionService.REFRESH_TOKEN, tokens.refreshToken());
        try {
            return llamada.ejecutar(tokens.accessToken());
        } catch (WebClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                throw new SesionVencidaException("El servicio rechazó el token renovado", e);
            }
            throw this.traducir(e);
        } catch (Exception e) {
            throw new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", e);
        }
    }

    private RuntimeException traducir(WebClientResponseException e) {
        if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
            return new RecursoNoEncontradoException("No encontramos lo que buscabas");
        }
        if (e.getStatusCode() == HttpStatus.FORBIDDEN) {
            return new AccesoDenegadoException("El servicio no le permite esta operación al perfil activo", e);
        }
        if (RechazoDelServicioException.esRechazo(e)) {
            return RechazoDelServicioException.de(e);
        }
        return new ServicioNoDisponibleException("El servicio respondió con un error", e);
    }

    private HttpSession sesionActual() {
        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        return request.getSession();
    }

    @FunctionalInterface
    public interface LlamadaAlApi<T> {
        T ejecutar(String accessToken) throws Exception;
    }
}
