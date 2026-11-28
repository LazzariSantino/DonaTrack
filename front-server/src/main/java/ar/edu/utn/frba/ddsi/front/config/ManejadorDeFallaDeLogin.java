package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.providers.CustomAuthProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ManejadorDeFallaDeLogin extends SimpleUrlAuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String destino = exception instanceof CustomAuthProvider.ServicioDeAutenticacionCaidoException
                ? "/login?servicio_caido"
                : "/login?error";
        this.getRedirectStrategy().sendRedirect(request, response, destino);
    }
}
