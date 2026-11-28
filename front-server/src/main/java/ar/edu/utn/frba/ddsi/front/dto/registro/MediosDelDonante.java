package ar.edu.utn.frba.ddsi.front.dto.registro;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class MediosDelDonante {
    private static final Map<String, String> TIPOS = Map.of("email", "EMAIL", "telefono", "SMS", "whatsapp", "WHATSAPP");

    private MediosDelDonante() {
    }

    static Map<String, Object> cuerpo(RegistroForm form, Map<String, Object> detalle) {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("medioDeContacto", form.getEmail());
        cuerpo.put("detalle", detalle);
        cuerpo.put("otrosMedios", opcionales(form));
        cuerpo.put("medioPredeterminado", TIPOS.getOrDefault(form.getMedioPredeterminado(), "EMAIL"));
        return cuerpo;
    }

    private static List<Map<String, String>> opcionales(RegistroForm form) {
        List<Map<String, String>> medios = new ArrayList<>();
        if (cargado(form.getTelefono())) {
            medios.add(Map.of("tipo", "SMS", "valor", form.getTelefono().trim()));
        }
        if (cargado(form.getWhatsapp())) {
            medios.add(Map.of("tipo", "WHATSAPP", "valor", form.getWhatsapp().trim()));
        }
        return medios;
    }

    private static boolean cargado(String valor) {
        return valor != null && !valor.isBlank();
    }
}
