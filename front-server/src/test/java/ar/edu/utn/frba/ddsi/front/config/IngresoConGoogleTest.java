package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.dto.IngresoConGoogleResponse;
import ar.edu.utn.frba.ddsi.front.dto.PerfilResponse;
import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.CuentaDeGoogleService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.RegistroConGoogle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IngresoConGoogleTest {

    private final AuthApiService auth = mock(AuthApiService.class);
    private final CuentaDeGoogleService cuentaDeGoogle = mock(CuentaDeGoogleService.class);
    private final SesionService sesiones = new SesionService();
    private final IngresoConGoogle ingreso = new IngresoConGoogle(auth, sesiones, cuentaDeGoogle);
    private final MockHttpServletRequest pedido = new MockHttpServletRequest();
    private final MockHttpServletResponse respuesta = new MockHttpServletResponse();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void conLaCuentaVinculadaEntraConSuUsuarioYSuPerfil() throws Exception {
        when(auth.loginConGoogle("id-token")).thenReturn(new IngresoConGoogleResponse("ana", this.tokens("DONANTE")));

        ingreso.onAuthenticationSuccess(pedido, respuesta, this.autenticacionDeGoogle());

        assertEquals("/panel", respuesta.getRedirectedUrl());
        assertEquals("ana", sesiones.usuario(pedido.getSession()));
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("ana", autenticacion.getName());
        assertTrue(autenticacion.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DONANTE")));
        assertNotNull(pedido.getSession().getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
    }

    @Test
    void sinCuentaVinculadaVaAlRegistroConLosDatosDeGoogle() throws Exception {
        when(auth.loginConGoogle("id-token")).thenThrow(this.error(HttpStatus.NOT_FOUND));

        ingreso.onAuthenticationSuccess(pedido, respuesta, this.autenticacionDeGoogle());

        assertEquals("/registro?con_google", respuesta.getRedirectedUrl());
        RegistroConGoogle datos = RegistroConGoogle.de(pedido.getSession()).orElseThrow();
        assertEquals("ana@gmail.com", datos.correo());
        assertEquals("Ana", datos.nombre());
        assertEquals("id-token", datos.idToken());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void siAuthNoContestaAvisaQueElServicioEstaCaido() throws Exception {
        when(auth.loginConGoogle(any())).thenThrow(new IllegalStateException("timeout"));

        ingreso.onAuthenticationSuccess(pedido, respuesta, this.autenticacionDeGoogle());

        assertEquals("/login?servicio_caido", respuesta.getRedirectedUrl());
    }

    @Test
    void desdeElPerfilVinculaLaCuentaYSigueConLaSesionDeDonaTrack() throws Exception {
        sesiones.guardar(pedido.getSession(), "ana", this.tokens("ENTIDAD"));
        when(cuentaDeGoogle.terminarVinculacion(any())).thenReturn(true);

        ingreso.onAuthenticationSuccess(pedido, respuesta, this.autenticacionDeGoogle());

        verify(cuentaDeGoogle).vincular("id-token");
        verify(auth, never()).loginConGoogle(any());
        assertEquals(IngresoConGoogle.RESULTADO_DE_LA_VINCULACION + "?estado=vinculada", respuesta.getRedirectedUrl());
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("ana", autenticacion.getName());
        assertTrue(autenticacion.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ENTIDAD")));
    }

    @Test
    void unaCuentaDeGoogleDeOtroNoSeVincula() throws Exception {
        sesiones.guardar(pedido.getSession(), "ana", this.tokens("DONANTE"));
        when(cuentaDeGoogle.terminarVinculacion(any())).thenReturn(true);
        when(cuentaDeGoogle.vincular("id-token")).thenThrow(new RechazoDelServicioException("ya vinculada", null));

        ingreso.onAuthenticationSuccess(pedido, respuesta, this.autenticacionDeGoogle());

        assertEquals(IngresoConGoogle.RESULTADO_DE_LA_VINCULACION + "?estado=ocupada", respuesta.getRedirectedUrl());
    }

    @Test
    void siGoogleFallaVuelveAdondeCorresponde() throws Exception {
        ingreso.onAuthenticationFailure(pedido, respuesta, new OAuth2AuthenticationException("access_denied"));
        assertEquals("/login?google_error", respuesta.getRedirectedUrl());

        when(cuentaDeGoogle.terminarVinculacion(any())).thenReturn(true);
        MockHttpServletResponse otra = new MockHttpServletResponse();
        ingreso.onAuthenticationFailure(pedido, otra, new OAuth2AuthenticationException("access_denied"));
        assertEquals(IngresoConGoogle.RESULTADO_DE_LA_VINCULACION + "?estado=error", otra.getRedirectedUrl());
    }

    private TokenResponse tokens(String rol) {
        return new TokenResponse("acceso", "refresco", rol, 12L, List.of(new PerfilResponse(rol, 12L)));
    }

    private WebClientResponseException error(HttpStatus estado) {
        return WebClientResponseException.create(estado.value(), estado.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], null);
    }

    private Authentication autenticacionDeGoogle() {
        OidcIdToken idToken = new OidcIdToken("id-token", Instant.now(), Instant.now().plusSeconds(300),
                Map.of("sub", "123", "email", "ana@gmail.com", "given_name", "Ana", "family_name", "Suárez"));
        return new OAuth2AuthenticationToken(new DefaultOidcUser(List.of(), idToken), List.of(), "google");
    }
}
