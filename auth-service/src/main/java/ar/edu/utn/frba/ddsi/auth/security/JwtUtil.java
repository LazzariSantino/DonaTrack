package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Perfil;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtUtil {

    public static final String EMISOR = "donatrack-auth-service";
    public static final String CLAIM_TIPO = "tipo";
    public static final String CLAIM_ROL = "rol";
    public static final String CLAIM_PERSONA_ID = "personaId";
    public static final String TIPO_ACCESS = "access";

    private static final Duration DURACION_TOKEN_DE_SERVICIO = Duration.ofMinutes(5);

    private final ClavesDeFirma claves;
    private final Duration duracionAccess;

    public JwtUtil(ClavesDeFirma claves,
                   @Value("${jwt.access-token.minutos}") long minutosAccess) {
        this.claves = claves;
        this.duracionAccess = Duration.ofMinutes(minutosAccess);
    }

    // El access token viaja con el PERFIL ACTIVO, no con todos los que tiene la cuenta:
    // quien entró como donante no debe poder operar como administrador con ese mismo token.
    // Cambiar de perfil es pedir un token nuevo.
    public String generarAccessToken(Usuario usuario, Perfil perfilActivo) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .header().keyId(claves.id()).and()
                .subject(usuario.getNombreDeUsuario())
                .issuer(EMISOR)
                .claim(CLAIM_TIPO, TIPO_ACCESS)
                .claim(CLAIM_ROL, perfilActivo.getRol().name())
                .claim(CLAIM_PERSONA_ID, perfilActivo.getPersonaId())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracionAccess)))
                .signWith(claves.privada(), Jwts.SIG.RS256)
                .compact();
    }

    // El refresh token no es un JWT: es un valor al azar que guarda auth (SesionesDeRefresco),
    // para poder rotarlo y revocarlo.

    public String generarTokenDeServicio(String servicio) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .header().keyId(claves.id()).and()
                .subject(servicio)
                .issuer(EMISOR)
                .claim(CLAIM_TIPO, TIPO_ACCESS)
                .claim(CLAIM_ROL, Roles.SERVICIO)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(DURACION_TOKEN_DE_SERVICIO)))
                .signWith(claves.privada(), Jwts.SIG.RS256)
                .compact();
    }

    public long segundosDeUnTokenDeServicio() {
        return DURACION_TOKEN_DE_SERVICIO.toSeconds();
    }

    // Verifica la firma, el vencimiento y el emisor. Si algo no cierra, lanza JwtException.
    public Claims leerClaims(String token) {
        return Jwts.parser()
                .verifyWith(claves.publica())
                .requireIssuer(EMISOR)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
