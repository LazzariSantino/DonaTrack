package ar.edu.utn.frba.ddsi.logistica.config;

import ar.edu.utn.frba.ddsi.common.mensajeria.PublicadorConfirmado;
import ar.edu.utn.frba.ddsi.common.mensajeria.RelayDeSalida;
import ar.edu.utn.frba.ddsi.common.mensajeria.TopologiaDeEventos;
import ar.edu.utn.frba.ddsi.logistica.repositories.morphia.MensajesPendientesDeLogistica;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.time.Duration;

@Configuration
@EnableRabbit
@Import(TopologiaDeEventos.class)
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        template.setMandatory(true);
        template.setObservationEnabled(true);
        template.setReturnsCallback(devuelto -> log.error("RabbitMQ devolvió un mensaje sin cola para {}: {}",
                devuelto.getRoutingKey(), devuelto.getReplyText()));
        return template;
    }

    @Bean
    public PublicadorConfirmado publicadorConfirmado(RabbitTemplate rabbitTemplate,
                                                     @Value("${donatrack.mensajeria.espera-de-confirmacion:PT5S}") Duration espera) {
        return new PublicadorConfirmado(rabbitTemplate, espera);
    }

    @Bean
    public RelayDeSalida relayDeSalida(MensajesPendientesDeLogistica mensajesPendientes,
                                       PublicadorConfirmado publicadorConfirmado) {
        return new RelayDeSalida(mensajesPendientes, publicadorConfirmado);
    }
}
