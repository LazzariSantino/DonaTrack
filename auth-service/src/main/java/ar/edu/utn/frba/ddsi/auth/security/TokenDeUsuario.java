package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.exceptions.NoAutenticadoException;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;

@Component
public class TokenDeUsuario {
    private static final String PREFIJO_BEARER = "Bearer ";

    private final JwtUtil jwtUtil;

    public TokenDeUsuario(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    public String nombreDeUsuario(String cabecera) {
        Claims claims = this.leer(cabecera);
        if (Roles.SERVICIO.equals(claims.get(JwtUtil.CLAIM_ROL, String.class))) {
            throw new NoAutenticadoException("Esta operación la pide la persona dueña de la cuenta");
        }
        return claims.getSubject();
    }

    Claims leer(String cabecera) {
        if (cabecera == null || !cabecera.startsWith(PREFIJO_BEARER)) {
            throw new NoAutenticadoException("Falta el token de acceso");
        }
        Claims claims;
        try {
            claims = jwtUtil.leerClaims(cabecera.substring(PREFIJO_BEARER.length()).trim());
        } catch (JwtException | IllegalArgumentException e) {
            throw new NoAutenticadoException("El token es inválido o está vencido");
        }
        if (!JwtUtil.TIPO_ACCESS.equals(claims.get(JwtUtil.CLAIM_TIPO, String.class))) {
            throw new NoAutenticadoException("El token no es un token de acceso");
        }
        return claims;
    }
}
