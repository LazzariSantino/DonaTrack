package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.VinculoConGoogle;
import ar.edu.utn.frba.ddsi.front.services.internal.WebApiCallerService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class CuentaDeGoogleService {
    private static final String VINCULANDO = "vinculandoGoogle";

    private final WebApiCallerService api;
    private final String url;
    private final ObjectProvider<ClientRegistrationRepository> registrosOAuth;

    public CuentaDeGoogleService(WebApiCallerService api, @Value("${gateway.url}") String baseUrl,
                                 ObjectProvider<ClientRegistrationRepository> registrosOAuth) {
        this.api = api;
        this.url = baseUrl + "/auth-service/usuarios/google";
        this.registrosOAuth = registrosOAuth;
    }

    public boolean habilitado() {
        return registrosOAuth.getIfAvailable() != null;
    }

    public VinculoConGoogle vinculo() {
        if (!this.habilitado()) {
            return null;
        }
        try {
            return api.get(url, VinculoConGoogle.class);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public VinculoConGoogle vincular(String idToken) {
        return api.put(url, Map.of("idToken", idToken), VinculoConGoogle.class);
    }

    public void desvincular() {
        api.delete(url);
    }

    public void empezarVinculacion(HttpSession sesion) {
        sesion.setAttribute(VINCULANDO, Boolean.TRUE);
    }

    public boolean terminarVinculacion(HttpSession sesion) {
        boolean vinculando = Boolean.TRUE.equals(sesion.getAttribute(VINCULANDO));
        sesion.removeAttribute(VINCULANDO);
        return vinculando;
    }
}
