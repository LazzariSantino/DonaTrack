package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.dto.IngresoConGoogleResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.CuentaDeGoogleService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.RegistroConGoogle;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.io.IOException;
import java.util.List;

public class IngresoConGoogle implements AuthenticationSuccessHandler, AuthenticationFailureHandler {
    public static final String RESULTADO_DE_LA_VINCULACION = "/cuenta/google/resultado";

    private static final Logger log = LoggerFactory.getLogger(IngresoConGoogle.class);

    private final AuthApiService authApiService;
    private final SesionService sesionService;
    private final CuentaDeGoogleService cuentaDeGoogle;
    private final SecurityContextRepository contextos = new HttpSessionSecurityContextRepository();

    public IngresoConGoogle(AuthApiService authApiService, SesionService sesionService,
                            CuentaDeGoogleService cuentaDeGoogle) {
        this.authApiService = authApiService;
        this.sesionService = sesionService;
        this.cuentaDeGoogle = cuentaDeGoogle;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication autenticacion) throws IOException {
        HttpSession sesion = request.getSession();
        boolean vinculando = cuentaDeGoogle.terminarVinculacion(sesion);
        if (!(autenticacion.getPrincipal() instanceof OidcUser usuarioDeGoogle)) {
            this.sinSesion(request, response);
            response.sendRedirect("/login?google_error");
            return;
        }
        String idToken = usuarioDeGoogle.getIdToken().getTokenValue();
        if (vinculando && sesionService.usuario(sesion) != null) {
            this.vincular(request, response, idToken);
            return;
        }

        IngresoConGoogleResponse ingreso;
        try {
            ingreso = authApiService.loginConGoogle(idToken);
        } catch (WebClientResponseException.NotFound e) {
            this.sinSesion(request, response);
            new RegistroConGoogle(idToken, usuarioDeGoogle.getEmail(), usuarioDeGoogle.getGivenName(),
                    usuarioDeGoogle.getFamilyName()).guardarEn(sesion);
            response.sendRedirect("/registro?con_google");
            return;
        } catch (WebClientResponseException.Unauthorized | WebClientResponseException.BadRequest e) {
            this.sinSesion(request, response);
            response.sendRedirect("/login?google_error");
            return;
        } catch (RuntimeException e) {
            log.error("No se pudo contactar al servicio de autenticación: {}", e.getMessage());
            this.sinSesion(request, response);
            response.sendRedirect("/login?servicio_caido");
            return;
        }

        sesionService.guardar(sesion, ingreso.nombreDeUsuario(), ingreso.tokens());
        this.autenticar(request, response, ingreso.nombreDeUsuario(), ingreso.tokens().rolActivo());
        response.sendRedirect(sesionService.tieneVariosPerfiles(sesion) ? "/seleccionar-perfil" : "/panel");
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException error) throws IOException {
        response.sendRedirect(cuentaDeGoogle.terminarVinculacion(request.getSession())
                ? RESULTADO_DE_LA_VINCULACION + "?estado=error"
                : "/login?google_error");
    }

    private void vincular(HttpServletRequest request, HttpServletResponse response, String idToken) throws IOException {
        HttpSession sesion = request.getSession();
        this.autenticar(request, response, sesionService.usuario(sesion), sesionService.rolActivo(sesion));
        String estado;
        try {
            cuentaDeGoogle.vincular(idToken);
            estado = "vinculada";
        } catch (RechazoDelServicioException e) {
            estado = "ocupada";
        } catch (RuntimeException e) {
            log.warn("No se pudo vincular la cuenta de Google de {}: {}", sesionService.usuario(sesion), e.getMessage());
            estado = "error";
        }
        response.sendRedirect(RESULTADO_DE_LA_VINCULACION + "?estado=" + estado);
    }

    private void autenticar(HttpServletRequest request, HttpServletResponse response, String usuario, String rol) {
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(new UsernamePasswordAuthenticationToken(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
        SecurityContextHolder.setContext(contexto);
        contextos.saveContext(contexto, request, response);
    }

    private void sinSesion(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        contextos.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
    }
}
