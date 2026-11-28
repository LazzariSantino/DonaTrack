package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.auth.exceptions.CredencialesInvalidasException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdentidadesDeGoogleTest {

    private static final String CLIENT_ID = "donatrack.apps.googleusercontent.com";

    private final KeyPair claves = generarClaves();

    @Test
    void unTokenDeGoogleParaDonaTrackDaElCorreo() throws Exception {
        IdentidadDeGoogle identidad = this.identidades(CLIENT_ID).verificar(
                this.token("https://accounts.google.com", CLIENT_ID, "ana@gmail.com", true, 300));

        assertEquals("1234567890", identidad.id());
        assertEquals("ana@gmail.com", identidad.correo());
        assertEquals("Ana", identidad.nombre());
    }

    @Test
    void unTokenParaOtraAplicacionNoSirve() throws Exception {
        String token = this.token("https://accounts.google.com", "otra-app", "ana@gmail.com", true, 300);

        assertThrows(CredencialesInvalidasException.class, () -> this.identidades(CLIENT_ID).verificar(token));
    }

    @Test
    void unTokenDeOtroEmisorNoSirve() throws Exception {
        String token = this.token("https://evil.example.com", CLIENT_ID, "ana@gmail.com", true, 300);

        assertThrows(CredencialesInvalidasException.class, () -> this.identidades(CLIENT_ID).verificar(token));
    }

    @Test
    void unTokenVencidoNoSirve() throws Exception {
        String token = this.token("accounts.google.com", CLIENT_ID, "ana@gmail.com", true, -600);

        assertThrows(CredencialesInvalidasException.class, () -> this.identidades(CLIENT_ID).verificar(token));
    }

    @Test
    void unCorreoSinVerificarNoSirve() throws Exception {
        String token = this.token("https://accounts.google.com", CLIENT_ID, "ana@gmail.com", false, 300);

        assertThrows(CredencialesInvalidasException.class, () -> this.identidades(CLIENT_ID).verificar(token));
    }

    @Test
    void sinClientIdElIngresoConGoogleEstaApagado() {
        assertThrows(BusinessException.class, () -> new IdentidadesDeGoogle("", "https://example.com/jwks").verificar("x"));
    }

    private IdentidadesDeGoogle identidades(String clientId) {
        IdentidadesDeGoogle identidades = new IdentidadesDeGoogle(clientId, "https://example.com/jwks");
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withPublicKey((RSAPublicKey) claves.getPublic()).build();
        decodificador.setJwtValidator(identidades.validador());
        return new IdentidadesDeGoogle(clientId, decodificador);
    }

    private String token(String emisor, String audiencia, String correo, boolean verificado, long segundos) throws Exception {
        Instant ahora = Instant.now();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), new JWTClaimsSet.Builder()
                .issuer(emisor)
                .audience(audiencia)
                .subject("1234567890")
                .claim("email", correo)
                .claim("email_verified", verificado)
                .claim("given_name", "Ana")
                .claim("family_name", "Suárez")
                .issueTime(Date.from(ahora.minusSeconds(Math.abs(segundos) + 60)))
                .expirationTime(Date.from(ahora.plusSeconds(segundos)))
                .build());
        jwt.sign(new RSASSASigner(claves.getPrivate()));
        return jwt.serialize();
    }

    private static KeyPair generarClaves() {
        try {
            KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
            generador.initialize(2048);
            return generador.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
