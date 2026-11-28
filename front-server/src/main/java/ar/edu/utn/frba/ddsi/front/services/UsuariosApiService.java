package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.logistica.ChoferForm;
import ar.edu.utn.frba.ddsi.front.services.internal.WebApiCallerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class UsuariosApiService {
    private final WebApiCallerService api;
    private final String baseUrl;

    public UsuariosApiService(WebApiCallerService api, @Value("${gateway.url}") String baseUrl) {
        this.api = api;
        this.baseUrl = baseUrl + "/auth-service";
    }

    public void darDeAltaChofer(ChoferForm form, Long legajo) {
        api.post(baseUrl + "/usuarios/alta-administrativa", Map.of(
                "nombreDeUsuario", form.getUsuario(),
                "email", form.getEmail(),
                "contrasenia", form.getPassword(),
                "rol", "CHOFER",
                "personaId", legajo), Object.class);
    }

    public void darDeBajaChofer(Long legajo) {
        api.delete(baseUrl + "/usuarios/alta-administrativa?rol=CHOFER&personaId=" + legajo);
    }
}
