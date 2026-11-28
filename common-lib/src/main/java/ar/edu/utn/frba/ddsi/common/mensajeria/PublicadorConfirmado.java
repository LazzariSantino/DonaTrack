package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class PublicadorConfirmado {

    private final RabbitTemplate rabbitTemplate;
    private final Duration esperaDeConfirmacion;

    public PublicadorConfirmado(RabbitTemplate rabbitTemplate, Duration esperaDeConfirmacion) {
        this.rabbitTemplate = rabbitTemplate;
        this.esperaDeConfirmacion = esperaDeConfirmacion;
    }

    public void publicar(MensajeDeEvento mensaje) {
        this.confirmar(mensaje, this.enviar(mensaje));
    }

    public CorrelationData enviar(MensajeDeEvento mensaje) {
        CorrelationData correlacion = new CorrelationData(mensaje.id());
        try {
            rabbitTemplate.send(ColaDeEventos.EXCHANGE, mensaje.routingKey(), mensaje.comoMensaje(), correlacion);
        } catch (org.springframework.amqp.AmqpException e) {
            throw new PublicacionFallidaException("No se pudo publicar en RabbitMQ: " + e.getMessage(), e);
        }
        return correlacion;
    }

    public void confirmar(MensajeDeEvento mensaje, CorrelationData correlacion) {
        try {
            CorrelationData.Confirm confirmacion = correlacion.getFuture()
                    .get(esperaDeConfirmacion.toMillis(), TimeUnit.MILLISECONDS);
            if (!confirmacion.ack()) {
                throw new PublicacionFallidaException("RabbitMQ rechazó el mensaje " + mensaje.id() + ": "
                        + confirmacion.reason());
            }
            if (correlacion.getReturned() != null) {
                throw new PublicacionFallidaException("Ninguna cola recibe la routing key " + mensaje.routingKey());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PublicacionFallidaException("Se interrumpió la espera de la confirmación", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new PublicacionFallidaException("RabbitMQ no confirmó el mensaje " + mensaje.id(), e);
        }
    }
}
