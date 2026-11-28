package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.notificaciones.config.TwilioConfig;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class NotificadorSMS implements Notificador {
    private final TwilioConfig twilioConfig;
    private final ClienteTwilio twilio;

    public NotificadorSMS(TwilioConfig twilioConfig, ClienteTwilio twilio) {
        this.twilioConfig = twilioConfig;
        this.twilio = twilio;
    }

    @Override
    public String medio() {
        return "SMS";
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
        // El número de WhatsApp de Twilio no sirve para SMS: cada canal tiene su origen.
        if (!StringUtils.hasText(twilioConfig.getSmsFrom())) {
            throw new IllegalStateException("Falta el número de origen de los SMS (TWILIO_SMS_FROM)");
        }
        twilio.enviar(twilioConfig.getSmsFrom(), destinatario.getValor(), notificacion.getMensaje());
    }
}
