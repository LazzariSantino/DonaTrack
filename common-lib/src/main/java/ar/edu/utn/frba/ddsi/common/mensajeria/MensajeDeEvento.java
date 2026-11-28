package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public record MensajeDeEvento(String id, String routingKey, String tipo, String cuerpo) {

    public static final String ENCABEZADO_DE_TIPO = "__TypeId__";

    public static MensajeDeEvento de(String routingKey, Object evento, MessageConverter conversor) {
        Message mensaje = conversor.toMessage(evento, new MessageProperties());
        Object tipo = mensaje.getMessageProperties().getHeaders().get(ENCABEZADO_DE_TIPO);
        return new MensajeDeEvento(UUID.randomUUID().toString(), routingKey,
                tipo == null ? evento.getClass().getName() : tipo.toString(),
                new String(mensaje.getBody(), StandardCharsets.UTF_8));
    }

    public Message comoMensaje() {
        MessageProperties propiedades = new MessageProperties();
        propiedades.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        propiedades.setContentEncoding(StandardCharsets.UTF_8.name());
        propiedades.setMessageId(id);
        propiedades.setHeader(ENCABEZADO_DE_TIPO, tipo);
        return new Message(cuerpo.getBytes(StandardCharsets.UTF_8), propiedades);
    }
}
