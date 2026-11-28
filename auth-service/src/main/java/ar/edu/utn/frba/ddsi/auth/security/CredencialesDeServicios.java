package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.exceptions.NoAutenticadoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

@Component
public class CredencialesDeServicios {
    private final byte[] secreto;
    private final Set<String> servicios;

    public CredencialesDeServicios(@Value("${donatrack.servicios.secreto}") String secreto,
                                   @Value("${donatrack.servicios.nombres}") Set<String> servicios) {
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        this.servicios = servicios;
    }

    public void verificar(String servicio, String secretoRecibido) {
        boolean secretoValido = secretoRecibido != null
                && MessageDigest.isEqual(secreto, secretoRecibido.getBytes(StandardCharsets.UTF_8));
        if (servicio == null || !servicios.contains(servicio) || !secretoValido) {
            throw new NoAutenticadoException("Las credenciales del servicio no son válidas");
        }
    }
}
