package ar.edu.utn.frba.ddsi.common.seguridad;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokensTest {

    private static final String SECRETO = "un-secreto-de-prueba-con-al-menos-32-bytes!!";
    private static final String ID_CLAVE = "clave-de-prueba";
    private static final KeyPair CLAVES_DE_AUTH = generar();
    private static final KeyPair OTRAS_CLAVES = generar();

    private final AuthDePrueba auth = new AuthDePrueba();
    private final JwtTokens jwtTokens = new JwtTokens(SECRETO, "logistica-service", auth);

    @Test
    void validaElAccessTokenDeUnaPersonaYLeeRolYPersona() {
        String token = tokenDeAuth("juan", Roles.DONANTE, 7, JwtTokens.TIPO_ACCESS);

        UsuarioAutenticado usuario = jwtTokens.validar(token);

        assertEquals("juan", usuario.nombre());
        assertEquals(Roles.DONANTE, usuario.rol());
        assertEquals(7L, usuario.personaId());
        assertTrue(usuario.esPersona(Roles.DONANTE, 7L));
    }

    @Test
    void validaElTokenDeUnChoferConSuLegajo() {
        UsuarioAutenticado usuario = jwtTokens.validar(tokenDeAuth("chofer", Roles.CHOFER, 3, JwtTokens.TIPO_ACCESS));

        assertEquals(Roles.CHOFER, usuario.rol());
        assertTrue(usuario.esPersona(Roles.CHOFER, 3L));
    }

    @Test
    void elRolAdminNoTienePersona() {
        UsuarioAutenticado usuario = jwtTokens.validar(tokenDeAuth("admin", Roles.ADMIN, null, JwtTokens.TIPO_ACCESS));

        assertNull(usuario.personaId());
    }

    @Test
    void validaElTokenDeServicioQueEmiteAuth() {
        UsuarioAutenticado servicio = jwtTokens.validar(tokenDeAuth("front-server", Roles.SERVICIO, null, JwtTokens.TIPO_ACCESS));

        assertEquals("front-server", servicio.nombre());
        assertEquals(Roles.SERVICIO, servicio.rol());
        assertNull(servicio.personaId());
    }

    @Test
    void rechazaUnRefreshToken() {
        String refresh = tokenDeAuth("juan", null, null, "refresh");

        assertThrows(JwtException.class, () -> jwtTokens.validar(refresh));
    }

    @Test
    void rechazaUnTokenFirmadoConUnaClaveQueAuthNoPublica() {
        String token = Jwts.builder()
                .header().keyId(ID_CLAVE).and()
                .subject("juan")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, Roles.ADMIN)
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(OTRAS_CLAVES.getPrivate(), Jwts.SIG.RS256)
                .compact();

        assertThrows(JwtException.class, () -> jwtTokens.validar(token));
    }

    @Test
    void rechazaUnTokenFirmadoConElSecretoCompartido() {
        String token = Jwts.builder()
                .header().keyId(ID_CLAVE).and()
                .subject("juan")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, Roles.ADMIN)
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        assertThrows(JwtException.class, () -> jwtTokens.validar(token));
    }

    @Test
    void rechazaUnTokenVencido() {
        String vencido = Jwts.builder()
                .header().keyId(ID_CLAVE).and()
                .subject("juan")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, Roles.DONANTE)
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(CLAVES_DE_AUTH.getPrivate(), Jwts.SIG.RS256)
                .compact();

        assertThrows(JwtException.class, () -> jwtTokens.validar(vencido));
    }

    @Test
    void rechazaUnTokenSinEmisorConocido() {
        String token = Jwts.builder()
                .header().keyId(ID_CLAVE).and()
                .subject("juan")
                .issuer("alguien-mas")
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, Roles.ADMIN)
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(CLAVES_DE_AUTH.getPrivate(), Jwts.SIG.RS256)
                .compact();

        assertThrows(JwtException.class, () -> jwtTokens.validar(token));
    }

    @Test
    void rechazaUnRolDesconocido() {
        String token = tokenDeAuth("juan", "SUPERUSUARIO", null, JwtTokens.TIPO_ACCESS);

        assertThrows(JwtException.class, () -> jwtTokens.validar(token));
    }

    @Test
    void lasClavesPublicasSeDescarganUnaSolaVez() {
        jwtTokens.validar(tokenDeAuth("juan", Roles.DONANTE, 7, JwtTokens.TIPO_ACCESS));
        jwtTokens.validar(tokenDeAuth("ana", Roles.DONANTE, 8, JwtTokens.TIPO_ACCESS));

        assertEquals(1, auth.descargas.get());
    }

    @Test
    void siAuthNoRespondeElTokenNoSeAcepta() {
        JwtTokens sinAuth = new JwtTokens(SECRETO, "logistica-service", new ClienteDeAuth() {
            @Override
            public String clavesPublicas() {
                throw new IllegalStateException("auth-service no responde");
            }

            @Override
            public TokenEmitido tokenDeServicio(String servicio, String secreto) {
                throw new IllegalStateException("auth-service no responde");
            }
        });

        assertThrows(JwtException.class,
                () -> sinAuth.validar(tokenDeAuth("juan", Roles.DONANTE, 7, JwtTokens.TIPO_ACCESS)));
    }

    @Test
    void elTokenDeServicioSeLoPideAAuthConLasCredencialesDelServicio() {
        String token = jwtTokens.tokenDeServicio();

        assertEquals("token-de-logistica-service", token);
        assertEquals(SECRETO, auth.secretoRecibido);
    }

    @Test
    void reutilizaElTokenDeServicioMientrasNoEstaPorVencer() {
        assertSame(jwtTokens.tokenDeServicio(), jwtTokens.tokenDeServicio());
        assertEquals(1, auth.tokensPedidos.get());
    }

    @Test
    void laInvitacionLaLeeOtroServicioConElMismoSecreto() {
        JwtTokens donaciones = new JwtTokens(SECRETO, "donaciones-service", auth);

        JwtTokens.Invitacion invitacion = jwtTokens.leerInvitacion(donaciones.invitacion(7L, "ana@mail.com"));

        assertEquals(7L, invitacion.donanteId());
        assertEquals("ana@mail.com", invitacion.email());
    }

    @Test
    void unaInvitacionNoSirveParaLlamarAUnServicio() {
        String invitacion = jwtTokens.invitacion(7L, "ana@mail.com");

        assertThrows(JwtException.class, () -> jwtTokens.validar(invitacion));
    }

    @Test
    void unAccessTokenNoEsUnaInvitacion() {
        String token = tokenDeAuth("juan", Roles.DONANTE, 7, JwtTokens.TIPO_ACCESS);

        assertThrows(JwtException.class, () -> jwtTokens.leerInvitacion(token));
    }

    @Test
    void sinPersonaAsociadaNoEsDuenioDeNada() {
        UsuarioAutenticado admin = new UsuarioAutenticado("admin", Roles.ADMIN, null);

        assertTrue(!admin.esPersona(Roles.DONANTE, 1L));
    }

    private String tokenDeAuth(String subject, String rol, Integer personaId, String tipo) {
        var builder = Jwts.builder()
                .header().keyId(ID_CLAVE).and()
                .subject(subject)
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, tipo)
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(CLAVES_DE_AUTH.getPrivate(), Jwts.SIG.RS256);
        if (rol != null) {
            builder.claim(JwtTokens.CLAIM_ROL, rol);
        }
        if (personaId != null) {
            builder.claim(JwtTokens.CLAIM_PERSONA_ID, personaId);
        }
        return builder.compact();
    }

    private static KeyPair generar() {
        try {
            KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
            generador.initialize(2048);
            return generador.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static class AuthDePrueba implements ClienteDeAuth {
        private final AtomicInteger descargas = new AtomicInteger();
        private final AtomicInteger tokensPedidos = new AtomicInteger();
        private String secretoRecibido;

        @Override
        public String clavesPublicas() {
            descargas.incrementAndGet();
            return ClavesPublicas.jwks((RSAPublicKey) CLAVES_DE_AUTH.getPublic(), ID_CLAVE);
        }

        @Override
        public TokenEmitido tokenDeServicio(String servicio, String secreto) {
            tokensPedidos.incrementAndGet();
            secretoRecibido = secreto;
            return new TokenEmitido("token-de-" + servicio, 300);
        }
    }
}
