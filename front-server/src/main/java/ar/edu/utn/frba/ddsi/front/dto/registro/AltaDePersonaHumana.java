package ar.edu.utn.frba.ddsi.front.dto.registro;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.front.services.GeocodificadorService;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class AltaDePersonaHumana implements TipoDeAlta {

    @Override
    public Map<String, String> datosFaltantes(RegistroForm form) {
        return new Faltantes()
                .exigir("nombre", form.getNombre(), "El nombre es obligatorio")
                .exigir("apellido", form.getApellido(), "El apellido es obligatorio")
                .exigir("documento", form.getDocumento(), "El documento es obligatorio")
                .revisarDocumento("documento", TipoDocumento.DNI, form.getDocumento())
                .exigirValor("fechaDeNacimiento", form.getFechaDeNacimiento(), "La fecha de nacimiento es obligatoria")
                .revisarNacimiento("fechaDeNacimiento", form.getFechaDeNacimiento(),
                        form.nacimientoMasAntiguo(), form.nacimientoMasReciente())
                .exigir("genero", form.getGenero(), "Elegí una opción")
                .exigirCalleYNumero("direccion", form.getDireccion())
                .exigir("localidadDonante", form.getLocalidadDonante(), "La localidad es obligatoria")
                .exigir("provinciaDonante", form.getProvinciaDonante(), "La provincia es obligatoria")
                .exigir("codigoPostalDonante", form.getCodigoPostalDonante(), "El código postal es obligatorio")
                .revisarMediosDelDonante(form)
                .comoMapa();
    }

    @Override
    public Optional<CalleYNumero> direccion(RegistroForm form) {
        return CalleYNumero.de(form.getDireccion());
    }

    @Override
    public String recurso() {
        return "/donantes";
    }

    @Override
    public Map<String, Object> cuerpo(RegistroForm form, GeocodificadorService geocodificador) {
        CalleYNumero direccion = form.calleYNumeroObligatoria();
        Map<String, Object> detalle = new HashMap<>();
        detalle.put("type", "humana");
        detalle.put("nombre", form.getNombre());
        detalle.put("apellido", form.getApellido());
        detalle.put("documento", form.getDocumento());
        detalle.put("fechaDeNacimiento", form.getFechaDeNacimiento().toString());
        detalle.put("genero", form.getGenero());
        detalle.put("calle", direccion.calle());
        detalle.put("altura", direccion.altura());
        detalle.put("localidad", form.getLocalidadDonante());
        detalle.put("provincia", form.getProvinciaDonante());
        detalle.put("codPostal", form.getCodigoPostalDonante());
        return MediosDelDonante.cuerpo(form, detalle);
    }

    @Override
    public String rolDelUsuario() {
        return "DONANTE";
    }
}
