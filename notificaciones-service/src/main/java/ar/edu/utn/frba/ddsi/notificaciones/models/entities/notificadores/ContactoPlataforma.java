package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;

// El destino de un aviso que no sale por ningún canal externo: la bandeja de la plataforma.
// El valor sólo dice de quién es la bandeja, no hay a dónde mandarlo.
public class ContactoPlataforma implements MedioDeContacto {
    private final String bandeja;

    public ContactoPlataforma(String bandeja) {
        if (!this.esDestinoValido(bandeja)) {
            throw new IllegalArgumentException("La bandeja de destino no puede estar vacía");
        }
        this.bandeja = bandeja;
    }

    @Override
    public boolean esDestinoValido(String bandeja) {
        return bandeja != null && !bandeja.isBlank();
    }

    @Override
    public String getValor() {
        return this.bandeja;
    }

    @Override
    public String getTipo() {
        return NotificadorPlataforma.MEDIO;
    }
}
