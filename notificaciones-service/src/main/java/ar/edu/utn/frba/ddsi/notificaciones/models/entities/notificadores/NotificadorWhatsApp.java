package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.notificaciones.config.TwilioConfig;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class NotificadorWhatsApp implements Notificador {
    private static final String CANAL = "whatsapp:";

    private final TwilioConfig twilioConfig;
    private final ClienteTwilio twilio;

    public NotificadorWhatsApp(TwilioConfig twilioConfig, ClienteTwilio twilio) {
        this.twilioConfig = twilioConfig;
        this.twilio = twilio;
    }

    @Override
    public String medio() {
        return "WHATSAPP";
    }

    @Override
    public boolean esFallaDelDestinatario(RuntimeException error) {
        return ClienteTwilio.esFallaDelDestinatario(error);
    }

    @Override
    public void notificar(Notificacion notificacion, MedioDeContacto destinatario) {
        if (destinatario.getValor() == null || destinatario.getValor().trim().isEmpty()) {
            throw new IllegalArgumentException("Destinatario vacío.");
        }
        if (!StringUtils.hasText(twilioConfig.getWhatsappFrom())) {
            throw new IllegalStateException("Falta el número de origen de WhatsApp (TWILIO_WHATSAPP_FROM)");
        }
        twilio.enviar(conCanal(twilioConfig.getWhatsappFrom()), conCanal(destinatario.getValor()), notificacion.getMensaje());
    }

    private static String conCanal(String numero) {
        String limpio = numero.trim();
        return limpio.startsWith(CANAL) ? limpio : CANAL + limpio;
    }
}
