package ar.edu.utn.frba.ddsi.logistica.dto.externo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// El proveedor devuelve la apiKey y el clientSecret una sola vez: la respuesta dice dónde
// guardarlos para no perderlos.
@JsonIgnoreProperties(ignoreUnknown = true)
public record RegistroGrupoResponse(String apiKey, String clientSecret, String instrucciones) {

    private static final String DONDE_GUARDARLOS = "Guardá estos dos valores en API_RUTAS_API_KEY y "
            + "API_RUTAS_CLIENT_SECRET (por ejemplo en .env.local, que no se versiona) y volvé a levantar "
            + "logística con API_RUTAS_MOCK_ENABLED=false. No se vuelven a mostrar.";

    public RegistroGrupoResponse conInstrucciones() {
        return new RegistroGrupoResponse(apiKey, clientSecret, DONDE_GUARDARLOS);
    }
}
