package ar.edu.utn.frba.ddsi.front.dto.donante;

import java.util.Map;

public record MedioDeContactoResponse(Long id, String tipo, String valor, boolean predeterminado) {

    private static final Map<String, String> TIPOS = Map.of(
            "EMAIL", "Correo",
            "SMS", "SMS",
            "WHATSAPP", "WhatsApp");

    public String tipoLegible() {
        return TIPOS.getOrDefault(tipo, tipo);
    }

    public boolean esCorreo() {
        return "EMAIL".equals(tipo);
    }

    public boolean esWhatsApp() {
        return "WHATSAPP".equals(tipo);
    }
}
