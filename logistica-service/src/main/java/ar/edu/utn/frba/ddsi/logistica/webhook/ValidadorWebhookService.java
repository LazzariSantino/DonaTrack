package ar.edu.utn.frba.ddsi.logistica.webhook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class ValidadorWebhookService {

    private static final Logger logger = LoggerFactory.getLogger(ValidadorWebhookService.class);

    @Value("${api.rutas.client-secret}")
    private String claveSecreta;

    private static final String ALGORITMO = "HmacSHA256";

    @PostConstruct
    public void init() {
        // Sin secreto, cualquiera podría firmar un callback válido: el servicio no arranca.
        if (!StringUtils.hasText(claveSecreta)) {
            throw new IllegalStateException(
                    "Falta API_RUTAS_CLIENT_SECRET, el secreto con el que se valida el webhook del planificador");
        }
    }

    public boolean validarFirma(String cuerpoPeticion, String firma) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            SecretKeySpec especificacionClaveSecreta = new SecretKeySpec(claveSecreta.getBytes(StandardCharsets.UTF_8), ALGORITMO);
            mac.init(especificacionClaveSecreta);

            byte[] hashBytes = mac.doFinal(cuerpoPeticion.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }

            String firmaEsperada = "sha256=" + hexString.toString();

            return MessageDigest.isEqual(
                    firma.getBytes(StandardCharsets.UTF_8),
                    firmaEsperada.getBytes(StandardCharsets.UTF_8)
            );

        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            logger.error("Error al validar la firma del webhook", e);
            return false;
        }
    }
}