package ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria;

import ar.edu.utn.frba.ddsi.common.mensajeria.MensajeDeEvento;
import dev.morphia.annotations.Embedded;
import lombok.Getter;

import java.time.LocalDateTime;

@Embedded
@Getter
public class MensajePendiente {
    private String idMensaje;
    private String routingKey;
    private String tipo;
    private String cuerpo;
    private LocalDateTime creado;

    protected MensajePendiente() {
    }

    public MensajePendiente(MensajeDeEvento mensaje, LocalDateTime creado) {
        this.idMensaje = mensaje.id();
        this.routingKey = mensaje.routingKey();
        this.tipo = mensaje.tipo();
        this.cuerpo = mensaje.cuerpo();
        this.creado = creado;
    }

    public MensajeDeEvento comoMensajeDeEvento() {
        return new MensajeDeEvento(idMensaje, routingKey, tipo, cuerpo);
    }
}
