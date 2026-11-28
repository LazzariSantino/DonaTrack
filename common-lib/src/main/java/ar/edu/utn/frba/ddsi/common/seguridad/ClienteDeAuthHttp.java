package ar.edu.utn.frba.ddsi.common.seguridad;

import org.springframework.web.client.RestTemplate;

import java.util.Map;

public class ClienteDeAuthHttp implements ClienteDeAuth {
    public static final String RUTA_CLAVES_PUBLICAS = "/auth-service/.well-known/jwks.json";
    public static final String RUTA_TOKEN_DE_SERVICIO = "/auth-service/auth/token-de-servicio";

    private final RestTemplate restTemplate;
    private final String urlAuth;

    public ClienteDeAuthHttp(RestTemplate restTemplate, String urlAuth) {
        this.restTemplate = restTemplate;
        this.urlAuth = urlAuth;
    }

    @Override
    public String clavesPublicas() {
        return restTemplate.getForObject(urlAuth + RUTA_CLAVES_PUBLICAS, String.class);
    }

    @Override
    public TokenEmitido tokenDeServicio(String servicio, String secreto) {
        return restTemplate.postForObject(urlAuth + RUTA_TOKEN_DE_SERVICIO,
                Map.of("servicio", servicio, "secreto", secreto), TokenEmitido.class);
    }
}
