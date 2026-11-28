package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.springframework.stereotype.Component;

// No todo aviso tiene que salir por un canal externo: el de administración, sin correo ni
// teléfono propios, vive sólo en la bandeja. Guardarlo ya es entregarlo.
@Component
public class NotificadorPlataforma implements Notificador {
    static final String MEDIO = "PLATAFORMA";

    @Override
    public String medio() {
        return MEDIO;
    }

    @Override
    public MedioDeContacto contactoPara(String destino) {
        return new ContactoPlataforma(destino);
    }

    @Override
    public void notificar(Notificacion notificacion, MedioDeContacto destinatario) {
        // Nada que mandar: la notificación queda en la bandeja al guardarse.
    }
}
