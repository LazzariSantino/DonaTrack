package ar.edu.utn.frba.ddsi.front.dto.registro;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.front.services.GeocodificadorService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AltaDePersonaJuridica implements TipoDeAlta {

    @Override
    public Map<String, String> datosFaltantes(RegistroForm form) {
        return new Faltantes()
                .exigir("razonSocial", form.getRazonSocial(), "La razón social es obligatoria")
                .exigir("tipoOrganizacion", form.getTipoOrganizacion(), "Elegí el tipo de organización")
                .exigir("rubro", form.getRubro(), "El rubro es obligatorio")
                .exigir("cuit", form.getCuit(), "El CUIT es obligatorio")
                .revisarDocumento("cuit", TipoDocumento.CUIT, form.getCuit())
                .revisarMediosDelDonante(form)
                .revisarRepresentantes(form.getRepresentantes(), true)
                .comoMapa();
    }

    @Override
    public Optional<CalleYNumero> direccion(RegistroForm form) {
        return Optional.empty();
    }

    @Override
    public String recurso() {
        return "/donantes";
    }

    @Override
    public Map<String, Object> cuerpo(RegistroForm form, GeocodificadorService geocodificador) {
        Map<String, Object> detalle = new HashMap<>();
        detalle.put("type", "juridica");
        detalle.put("razonSocial", form.getRazonSocial());
        detalle.put("tipo", form.getTipoOrganizacion());
        detalle.put("rubro", form.getRubro());
        detalle.put("cuit", form.getCuit());
        detalle.put("representantes", this.representantesDe(form));
        return MediosDelDonante.cuerpo(form, detalle);
    }

    private List<Map<String, Object>> representantesDe(RegistroForm form) {
        List<Map<String, Object>> representantes = new ArrayList<>();
        form.representantesCargados().forEach(r -> representantes.add(Map.of(
                "nombre", r.getNombre().trim(),
                "apellido", r.getApellido().trim(),
                "medioDeContacto", r.getEmail().trim())));
        String representante = form.getRepresentante();
        if (representante != null && !representante.isBlank()) {
            String[] partes = representante.trim().split("\\s+", 2);
            representantes.add(Map.of(
                    "nombre", partes[0],
                    "apellido", partes.length > 1 ? partes[1] : "",
                    "medioDeContacto", form.getEmail()));
        }
        return representantes;
    }

    @Override
    public String rolDelUsuario() {
        return "DONANTE";
    }
}
