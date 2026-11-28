package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.common.seguridad.ClavesPublicas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

@Component
public class ClavesDeFirma {
    private static final Logger log = LoggerFactory.getLogger(ClavesDeFirma.class);
    private static final String INICIO = "-----BEGIN PRIVATE KEY-----";
    private static final String FIN = "-----END PRIVATE KEY-----";

    private final RSAPrivateCrtKey privada;
    private final RSAPublicKey publica;
    private final String id;

    public ClavesDeFirma(@Value("${jwt.claves.archivo}") String archivo) throws IOException, GeneralSecurityException {
        Path ruta = Path.of(archivo).toAbsolutePath();
        if (Files.notExists(ruta)) {
            this.generar(ruta);
        }
        this.privada = leer(ruta);
        KeyFactory fabrica = KeyFactory.getInstance("RSA");
        this.publica = (RSAPublicKey) fabrica.generatePublic(
                new RSAPublicKeySpec(privada.getModulus(), privada.getPublicExponent()));
        this.id = huella(publica);
    }

    public RSAPrivateCrtKey privada() {
        return privada;
    }

    public RSAPublicKey publica() {
        return publica;
    }

    public String id() {
        return id;
    }

    public String jwks() {
        return ClavesPublicas.jwks(publica, id);
    }

    private void generar(Path ruta) throws IOException, GeneralSecurityException {
        KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
        generador.initialize(2048);
        byte[] pkcs8 = generador.generateKeyPair().getPrivate().getEncoded();
        String pem = INICIO + "\n" + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(pkcs8) + "\n" + FIN + "\n";

        Files.createDirectories(ruta.getParent());
        Path temporal = Files.createTempFile(ruta.getParent(), "clave", ".tmp");
        try {
            Files.writeString(temporal, pem);
            Files.createLink(ruta, temporal);
            log.info("Se generó la clave de firma de los tokens en {}", ruta);
        } catch (FileAlreadyExistsException e) {
            log.info("Otra instancia ya generó la clave de firma; se usa esa");
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private static RSAPrivateCrtKey leer(Path ruta) throws IOException, GeneralSecurityException {
        String contenido = Files.readString(ruta).replace(INICIO, "").replace(FIN, "").replaceAll("\\s", "");
        return (RSAPrivateCrtKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(contenido)));
    }

    private static String huella(RSAPublicKey clave) throws GeneralSecurityException {
        byte[] resumen = MessageDigest.getInstance("SHA-256").digest(clave.getEncoded());
        return Base64.getUrlEncoder().withoutPadding().encodeToString(resumen).substring(0, 16);
    }
}
