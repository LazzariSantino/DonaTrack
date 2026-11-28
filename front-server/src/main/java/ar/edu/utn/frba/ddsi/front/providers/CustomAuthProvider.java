package ar.edu.utn.frba.ddsi.front.providers;

import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;

@Component
public class CustomAuthProvider implements AuthenticationProvider {
    private static final Logger log = LoggerFactory.getLogger(CustomAuthProvider.class);

    private final AuthApiService authApiService;
    private final SesionService sesionService;

    public CustomAuthProvider(AuthApiService authApiService, SesionService sesionService) {
        this.authApiService = authApiService;
        this.sesionService = sesionService;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String usuario = authentication.getName();
        String contrasenia = authentication.getCredentials().toString();

        TokenResponse tokens;
        try {
            tokens = authApiService.login(usuario, contrasenia);
        } catch (WebClientResponseException.Unauthorized | WebClientResponseException.BadRequest e) {
            throw new BadCredentialsException("Usuario o contraseña incorrectos");
        } catch (RuntimeException e) {
            log.error("No se pudo contactar al servicio de autenticación: {}", e.getMessage());
            throw new ServicioDeAutenticacionCaidoException();
        }
        if (tokens == null || tokens.accessToken() == null) {
            throw new BadCredentialsException("Usuario o contraseña incorrectos");
        }

        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        sesionService.guardar(request.getSession(), usuario, tokens);

        List<GrantedAuthority> autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + tokens.rolActivo()));
        return new UsernamePasswordAuthenticationToken(usuario, null, autoridades);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    public static class ServicioDeAutenticacionCaidoException extends AuthenticationException {
        public ServicioDeAutenticacionCaidoException() {
            super("No pudimos validar tus datos en este momento. Intentá de nuevo en unos minutos.");
        }
    }
}
