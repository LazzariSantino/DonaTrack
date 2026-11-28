package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class CierreDeSesionEnAuthTest {

    private final AuthApiService authApi = mock(AuthApiService.class);
    private final CierreDeSesionEnAuth cierre = new CierreDeSesionEnAuth(authApi);

    @Test
    void alCerrarSesionSeRevocaElRefreshTokenEnAuth() {
        MockHttpServletRequest pedido = new MockHttpServletRequest("POST", "/logout");
        pedido.getSession().setAttribute(SesionService.REFRESH_TOKEN, "el-refresh-de-la-sesion");

        cierre.logout(pedido, new MockHttpServletResponse(), null);

        verify(authApi).logout("el-refresh-de-la-sesion");
    }

    @Test
    void sinSesionNoHayNadaQueRevocar() {
        cierre.logout(new MockHttpServletRequest("POST", "/logout"), new MockHttpServletResponse(), null);

        verify(authApi, never()).logout(anyString());
    }

    // Si auth no responde, la persona sale igual del front.
    @Test
    void siAuthNoRespondeElLogoutSigue() {
        MockHttpServletRequest pedido = new MockHttpServletRequest("POST", "/logout");
        pedido.getSession().setAttribute(SesionService.REFRESH_TOKEN, "el-refresh-de-la-sesion");
        doThrow(new IllegalStateException("auth caído")).when(authApi).logout(anyString());

        assertDoesNotThrow(() -> cierre.logout(pedido, new MockHttpServletResponse(), null));
    }
}
