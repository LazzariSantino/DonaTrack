package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageListener;
import org.springframework.amqp.rabbit.annotation.RabbitListenerConfigurer;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerEndpoint;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistrar;

public class ReceptorDeEventos implements MessageListener, RabbitListenerConfigurer {

    private static final Logger log = LoggerFactory.getLogger(ReceptorDeEventos.class);

    private final BandejaDeEntrada<?> bandeja;
    private final String[] colas;

    public ReceptorDeEventos(BandejaDeEntrada<?> bandeja, ManejadoresDeEventos manejadores) {
        this.bandeja = bandeja;
        this.colas = manejadores.colas();
    }

    @Override
    public void configureRabbitListeners(RabbitListenerEndpointRegistrar registrar) {
        SimpleRabbitListenerEndpoint endpoint = new SimpleRabbitListenerEndpoint();
        endpoint.setId("receptorDeEventos");
        endpoint.setQueueNames(colas);
        endpoint.setMessageListener(this);
        registrar.registerEndpoint(endpoint);
    }

    @Override
    public void onMessage(Message mensaje) {
        String cola = mensaje.getMessageProperties().getConsumerQueue();
        String id = mensaje.getMessageProperties().getMessageId();
        if (bandeja.registrar(mensaje)) {
            log.info("Mensaje {} de {} guardado en la bandeja de entrada", id, cola);
        } else {
            log.info("Mensaje {} de {} repetido: ya estaba en la bandeja de entrada, se descarta", id, cola);
        }
    }
}
