package ar.edu.utn.frba.ddsi.front.dto.registro;

import ar.edu.utn.frba.ddsi.front.services.GeocodificadorService;

import java.util.Map;
import java.util.Optional;

public interface TipoDeAlta {
    TipoDeAlta PERSONA_HUMANA = new AltaDePersonaHumana();
    TipoDeAlta PERSONA_JURIDICA = new AltaDePersonaJuridica();
    TipoDeAlta ENTIDAD = new AltaDeEntidad();

    Map<String, String> datosFaltantes(RegistroForm form);

    Optional<CalleYNumero> direccion(RegistroForm form);

    String recurso();

    Map<String, Object> cuerpo(RegistroForm form, GeocodificadorService geocodificador);

    String rolDelUsuario();
}
