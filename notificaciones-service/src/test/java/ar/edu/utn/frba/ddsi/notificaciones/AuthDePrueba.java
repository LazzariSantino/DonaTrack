package ar.edu.utn.frba.ddsi.notificaciones;

import ar.edu.utn.frba.ddsi.common.seguridad.ClavesPublicas;
import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public final class AuthDePrueba {
    private static final String ID = "clave-de-prueba";
    private static final KeyPair CLAVES = generar();

    private AuthDePrueba() {
    }

    public static void configurar(ClienteDeAuth auth) {
        when(auth.clavesPublicas()).thenReturn(ClavesPublicas.jwks((RSAPublicKey) CLAVES.getPublic(), ID));
        when(auth.tokenDeServicio(any(), any())).thenAnswer(pedido -> new ClienteDeAuth.TokenEmitido(
                firmar(Jwts.builder()
                        .subject(pedido.getArgument(0))
                        .issuer(JwtTokens.EMISOR_AUTH)
                        .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                        .claim(JwtTokens.CLAIM_ROL, Roles.SERVICIO)
                        .expiration(Date.from(Instant.now().plusSeconds(300)))), 300));
    }

    public static String firmar(JwtBuilder token) {
        return token.header().keyId(ID).and()
                .signWith(CLAVES.getPrivate(), Jwts.SIG.RS256)
                .compact();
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
}
