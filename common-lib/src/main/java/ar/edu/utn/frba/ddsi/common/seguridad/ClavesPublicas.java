package ar.edu.utn.frba.ddsi.common.seguridad;

import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.LocatorAdapter;
import io.jsonwebtoken.security.Jwk;
import io.jsonwebtoken.security.Jwks;

import java.math.BigInteger;
import java.security.Key;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class ClavesPublicas extends LocatorAdapter<Key> {
    private static final Duration ESPERA_ENTRE_DESCARGAS = Duration.ofSeconds(10);

    private final Supplier<String> jwks;
    private final Map<String, Key> porId = new ConcurrentHashMap<>();
    private Instant ultimaDescarga = Instant.EPOCH;

    public ClavesPublicas(Supplier<String> jwks) {
        this.jwks = jwks;
    }

    @Override
    protected Key locate(JwsHeader cabecera) {
        String id = cabecera.getKeyId();
        if (id == null) {
            throw new JwtException("El token no indica con qué clave se firmó");
        }
        Key clave = porId.get(id);
        if (clave == null) {
            this.descargar();
            clave = porId.get(id);
        }
        if (clave == null) {
            throw new JwtException("El token se firmó con una clave que auth-service no publica");
        }
        return clave;
    }

    private synchronized void descargar() {
        Instant ahora = Instant.now();
        if (ahora.isBefore(ultimaDescarga.plus(ESPERA_ENTRE_DESCARGAS))) {
            return;
        }
        ultimaDescarga = ahora;
        String json;
        try {
            json = jwks.get();
        } catch (RuntimeException e) {
            throw new JwtException("No se pudieron descargar las claves públicas de auth-service", e);
        }
        for (Jwk<?> jwk : Jwks.setParser().build().parse(json).getKeys()) {
            if (jwk.getId() != null) {
                porId.put(jwk.getId(), jwk.toKey());
            }
        }
    }

    public static String jwks(RSAPublicKey clave, String id) {
        return "{\"keys\":[{\"kty\":\"RSA\",\"use\":\"sig\",\"alg\":\"RS256\",\"kid\":\"" + id
                + "\",\"n\":\"" + base64Url(clave.getModulus()) + "\",\"e\":\""
                + base64Url(clave.getPublicExponent()) + "\"}]}";
    }

    private static String base64Url(BigInteger numero) {
        byte[] bytes = numero.toByteArray();
        if (bytes.length > 1 && bytes[0] == 0) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
