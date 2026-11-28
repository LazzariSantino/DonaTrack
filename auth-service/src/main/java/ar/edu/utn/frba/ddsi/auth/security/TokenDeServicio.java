package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.exceptions.AccesoDenegadoException;
import ar.edu.utn.frba.ddsi.auth.exceptions.NoAutenticadoException;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;

// El registro y la vinculación de perfiles atan una cuenta a una persona de donaciones-service.
// Solo los puede pedir el front, que crea a esa persona primero: el pedido trae su token de
// servicio. Si se aceptara de cualquiera, alguien podría atarse a un donante ajeno.
@Component
public class TokenDeServicio {
    private static final String PREFIJO_BEARER = "Bearer ";

    private final JwtUtil jwtUtil;

    public TokenDeServicio(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    public void verificar(String cabecera) {
        if (!Roles.SERVICIO.equals(this.leer(cabecera).get(JwtUtil.CLAIM_ROL, String.class))) {
            throw new AccesoDenegadoException("Esta operación la puede pedir solamente otro servicio de DonaTrack");
        }
    }

    private Claims leer(String cabecera) {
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
