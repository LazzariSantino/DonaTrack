package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoFactory;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;

public interface Notificador {
    void notificar(Notificacion notificacion, MedioDeContacto destinatario);
    String medio();

    default boolean esFallaDelDestinatario(RuntimeException error) {
        return false;
    }

    // Cada canal sabe a qué clase de dirección manda: un correo, un teléfono o la bandeja.
    default MedioDeContacto contactoPara(String destino) {
        return ContactoFactory.crearContacto(this.medio(), destino);
    }
}
