package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;

// Al cerrar sesión, además de invalidar la sesión del front, se le pide a auth-service que
// revoque el refresh token: si alguien lo hubiera copiado, deja de servir. Corre antes de
// que se invalide la sesión, que es donde está guardado.
// Si auth no responde, el logout del front sigue igual: la persona sale de todos modos.
public class CierreDeSesionEnAuth implements LogoutHandler {
    private static final Logger log = LoggerFactory.getLogger(CierreDeSesionEnAuth.class);

    private final AuthApiService authApiService;

    public CierreDeSesionEnAuth(AuthApiService authApiService) {
        this.authApiService = authApiService;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication autenticacion) {
        HttpSession sesion = request.getSession(false);
        Object refreshToken = sesion == null ? null : sesion.getAttribute(SesionService.REFRESH_TOKEN);
        if (!(refreshToken instanceof String token) || token.isBlank()) {
            return;
        }
        try {
            authApiService.logout(token);
        } catch (RuntimeException e) {
            log.warn("No se pudo revocar el refresh token en auth-service: {}", e.getMessage());
        }
    }
}
