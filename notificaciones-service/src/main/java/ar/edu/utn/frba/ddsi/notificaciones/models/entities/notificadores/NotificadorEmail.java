package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class NotificadorEmail implements Notificador {
    // Sin credenciales de correo el servicio tiene que levantar igual: el aviso queda
    // registrado como fallido y el resto del sistema sigue andando.
    private final ClienteBrevo brevo;
    private final String remitente;

    public NotificadorEmail(ClienteBrevo brevo, @Value("${donatrack.correo.remitente}") String remitente) {
        this.brevo = brevo;
        this.remitente = remitente;
    }

    @Override
    public String medio() {
        return "EMAIL";
    }

    @Override
    public boolean esFallaDelDestinatario(RuntimeException error) {
        return ClienteBrevo.esFallaDelDestinatario(error);
    }

    @Override
    public void notificar(Notificacion notificacion, MedioDeContacto destinatario) {
        brevo.enviar(remitente, destinatario.getValor(), notificacion.asunto(), notificacion.getMensaje());
    }
}
