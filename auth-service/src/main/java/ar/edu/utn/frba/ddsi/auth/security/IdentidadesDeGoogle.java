package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.auth.exceptions.CredencialesInvalidasException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class IdentidadesDeGoogle {

    private static final Set<String> EMISORES = Set.of("https://accounts.google.com", "accounts.google.com");

    private final String clientId;
    private final String jwksUri;
    private volatile JwtDecoder decodificador;

    @Autowired
    public IdentidadesDeGoogle(@Value("${donatrack.sso.google.client-id:}") String clientId,
                               @Value("${donatrack.sso.google.jwks-uri:https://www.googleapis.com/oauth2/v3/certs}") String jwksUri) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.jwksUri = jwksUri;
    }

    IdentidadesDeGoogle(String clientId, JwtDecoder decodificador) {
        this(clientId, "");
        this.decodificador = decodificador;
    }

    public IdentidadDeGoogle verificar(String idToken) {
        if (clientId.isEmpty()) {
            throw new BusinessException("El ingreso con Google no está habilitado");
        }
        if (idToken == null || idToken.isBlank()) {
            throw new BusinessException("Falta el token de Google");
        }
        Jwt jwt;
        try {
            jwt = this.decodificador().decode(idToken);
        } catch (JwtException e) {
            throw new CredencialesInvalidasException("Google no pudo confirmar tu identidad");
        }
        String correo = jwt.getClaimAsString("email");
        if (correo == null || !Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            throw new CredencialesInvalidasException("Tu cuenta de Google no tiene un correo verificado");
        }
        return new IdentidadDeGoogle(jwt.getSubject(), correo, jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"));
    }

    private JwtDecoder decodificador() {
        if (decodificador == null) {
            NimbusJwtDecoder nimbus = NimbusJwtDecoder.withJwkSetUri(jwksUri).build();
            nimbus.setJwtValidator(this.validador());
            decodificador = nimbus;
        }
        return decodificador;
    }

    OAuth2TokenValidator<Jwt> validador() {
        OAuth2TokenValidator<Jwt> emisor = jwt -> EMISORES.contains(jwt.getClaimAsString("iss"))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Emisor desconocido", null));
        OAuth2TokenValidator<Jwt> audiencia = jwt -> jwt.getAudience() != null && jwt.getAudience().contains(clientId)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "El token es para otra aplicación", null));
        return new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), emisor, audiencia);
    }
}
