package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class TopologiaDeEventos {

    @Bean
    public DirectExchange eventosExchange() {
        return new DirectExchange(ColaDeEventos.EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange eventosDescartadosExchange() {
        return new DirectExchange(ColaDeEventos.EXCHANGE_DE_DESCARTE, true, false);
    }

    @Bean
    public Declarables colasDeEventos(DirectExchange eventosExchange, DirectExchange eventosDescartadosExchange) {
        List<Declarable> declaraciones = new ArrayList<>();
        for (ColaDeEventos cola : ColaDeEventos.values()) {
            Queue principal = QueueBuilder.durable(cola.nombre())
                    .deadLetterExchange(ColaDeEventos.EXCHANGE_DE_DESCARTE)
                    .deadLetterRoutingKey(cola.nombre())
                    .build();
            Queue descarte = QueueBuilder.durable(cola.colaDeDescarte()).build();
            declaraciones.add(principal);
            declaraciones.add(descarte);
            declaraciones.add(BindingBuilder.bind(principal).to(eventosExchange).with(cola.routingKey()));
            declaraciones.add(BindingBuilder.bind(descarte).to(eventosDescartadosExchange).with(cola.nombre()));
        }
        return new Declarables(declaraciones);
    }
}
