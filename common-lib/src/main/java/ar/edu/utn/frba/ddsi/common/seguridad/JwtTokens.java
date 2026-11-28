package ar.edu.utn.frba.ddsi.common.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

// Valida los tokens que llegan a un servicio y consigue el token con el que ese servicio
// se identifica cuando llama a otro. auth-service firma todos los tokens de acceso con su
// clave privada (RS256); acá se validan con las claves públicas que publica. El secreto
// compartido (jwt.secret) solo firma las invitaciones y es la credencial con la que el
// servicio le pide su token a auth-service.
public class JwtTokens {

    public static final String EMISOR_AUTH = "donatrack-auth-service";
    public static final String EMISOR_SERVICIO = "donatrack-servicio";
    public static final String CLAIM_TIPO = "tipo";
    public static final String CLAIM_ROL = "rol";
    public static final String CLAIM_PERSONA_ID = "personaId";
    public static final String TIPO_ACCESS = "access";
    public static final String TIPO_INVITACION = "invitacion";
    public static final Duration DURACION_INVITACION = Duration.ofDays(30);

    // Se renueva con este margen para que no venza en el camino hacia el otro servicio.
    private static final Duration MARGEN_DE_RENOVACION = Duration.ofSeconds(30);

    private final SecretKey clave;
    private final String secreto;
    private final String nombreServicio;
    private final ClienteDeAuth auth;
    private final ClavesPublicas clavesPublicas;

    private String tokenServicio;
    private Instant vencimientoTokenServicio = Instant.EPOCH;

    public JwtTokens(String secreto, String nombreServicio, ClienteDeAuth auth) {
        // HS256 exige al menos 32 bytes; si el secreto es más corto el servicio no arranca.
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.secreto = secreto;
        this.nombreServicio = nombreServicio;
        this.auth = auth;
        this.clavesPublicas = new ClavesPublicas(auth::clavesPublicas);
    }

    // Verifica firma y vencimiento, y que el token sea de acceso. Un refresh token tiene
    // firma válida pero no sirve para llamar a un servicio.
    public UsuarioAutenticado validar(String token) {
        Claims claims = Jwts.parser()
                .keyLocator(clavesPublicas)
                .requireIssuer(EMISOR_AUTH)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (!TIPO_ACCESS.equals(claims.get(CLAIM_TIPO, String.class))) {
            throw new JwtException("El token no es un access token");
        }

        String rol = claims.get(CLAIM_ROL, String.class);
        if (rol == null || !(Roles.DE_PERSONAS.contains(rol) || Roles.SERVICIO.equals(rol))) {
            throw new JwtException("El token no trae un rol válido");
        }

        return new UsuarioAutenticado(claims.getSubject(), rol, leerPersonaId(claims));
    }

    public String invitacion(Long donanteId, String email) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(email)
                .issuer(EMISOR_SERVICIO)
                .claim(CLAIM_TIPO, TIPO_INVITACION)
                .claim(CLAIM_PERSONA_ID, donanteId)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(DURACION_INVITACION)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public Invitacion leerInvitacion(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long donanteId = leerPersonaId(claims);
        if (!TIPO_INVITACION.equals(claims.get(CLAIM_TIPO, String.class)) || donanteId == null
                || claims.getSubject() == null) {
            throw new JwtException("El token no es una invitación");
        }
        return new Invitacion(donanteId, claims.getSubject());
    }

    public record Invitacion(Long donanteId, String email) {
    }

    // Jackson puede devolver el número como Integer o como Long según su tamaño.
    private Long leerPersonaId(Claims claims) {
        Object valor = claims.get(CLAIM_PERSONA_ID);
        return valor instanceof Number numero ? numero.longValue() : null;
    }

    // Token con el que este servicio se identifica ante otro. Se lo pide a auth-service con
    // sus credenciales y lo reutiliza hasta que está por vencer.
    public synchronized String tokenDeServicio() {
        Instant ahora = Instant.now();
        if (tokenServicio == null || ahora.isAfter(vencimientoTokenServicio.minus(MARGEN_DE_RENOVACION))) {
            ClienteDeAuth.TokenEmitido emitido = auth.tokenDeServicio(nombreServicio, secreto);
            tokenServicio = emitido.accessToken();
            vencimientoTokenServicio = ahora.plusSeconds(emitido.expiraEnSegundos());
        }
        return tokenServicio;
    }
}
