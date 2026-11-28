package ar.edu.utn.frba.ddsi.front.dto.registro;

import ar.edu.utn.frba.ddsi.front.services.GeocodificadorService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AltaDeEntidad implements TipoDeAlta {

    private static final List<String> CANALES_DEL_TELEFONO = List.of("WHATSAPP", "SMS");

    @Override
    public Map<String, String> datosFaltantes(RegistroForm form) {
        Map<String, String> faltan = new Faltantes()
                .exigir("razonSocialEntidad", form.getRazonSocialEntidad(), "El nombre de la entidad es obligatorio")
                .exigir("tipoEntidad", form.getTipoEntidad(), "Elegí el tipo de entidad")
                .exigirCalleYNumero("calle", form.getCalle())
                .exigir("localidad", form.getLocalidad(), "La localidad es obligatoria")
                .exigir("provincia", form.getProvincia(), "La provincia es obligatoria")
                .exigir("codigoPostal", form.getCodigoPostal(), "El código postal es obligatorio")
                .exigir("telefonoEntidad", form.getTelefonoEntidad(), "El teléfono de la entidad es obligatorio")
                .revisarRepresentantes(form.getRepresentantes(), false)
                .comoMapa();
        if (!CANALES_DEL_TELEFONO.contains(form.getCanalTelefonoEntidad())) {
            faltan = new HashMap<>(faltan);
            faltan.put("canalTelefonoEntidad", "Elegí si le avisamos por WhatsApp o por SMS");
        }
        return faltan;
    }

    @Override
    public Optional<CalleYNumero> direccion(RegistroForm form) {
        return CalleYNumero.de(form.getCalle());
    }

    @Override
    public String recurso() {
        return "/entidades";
    }

    @Override
    public Map<String, Object> cuerpo(RegistroForm form, GeocodificadorService geocodificador) {
        CalleYNumero direccion = form.calleYNumeroObligatoria();
        Map<String, Object> cuerpo = new HashMap<>();
        geocodificador.coordenadasDe(direccion.calle(), direccion.altura(), form.getLocalidad(), form.getProvincia())
                .ifPresent(c -> {
                    cuerpo.put("latitud", c.latitud());
                    cuerpo.put("longitud", c.longitud());
                });
        cuerpo.put("tipo", form.getTipoEntidad());
        cuerpo.put("razonSocial", form.getRazonSocialEntidad());
        cuerpo.put("calle", direccion.calle());
        cuerpo.put("altura", direccion.altura());
        cuerpo.put("departamento", form.getPiso());
        cuerpo.put("localidad", form.getLocalidad());
        cuerpo.put("provincia", form.getProvincia());
        cuerpo.put("codPostal", form.getCodigoPostal());
        cuerpo.put("medioDeContacto", this.telefonoNormalizado(form.getTelefonoEntidad()));
        cuerpo.put("tipoMedioDeContacto", form.getCanalTelefonoEntidad());
        cuerpo.put("correosPersonasRepresentantes", this.correosDeRepresentantes(form));
        return cuerpo;
    }

    private List<String> correosDeRepresentantes(RegistroForm form) {
        List<String> correos = new ArrayList<>(List.of(form.getEmail().trim()));
        form.representantesCargados().stream()
                .map(r -> r.getEmail().trim())
                .filter(correo -> correos.stream().noneMatch(correo::equalsIgnoreCase))
                .forEach(correos::add);
        return correos;
    }

    private String telefonoNormalizado(String telefono) {
        return telefono == null ? null : telefono.replaceAll("[^0-9+]", "");
    }

    @Override
    public String rolDelUsuario() {
        return "ENTIDAD";
    }
}
