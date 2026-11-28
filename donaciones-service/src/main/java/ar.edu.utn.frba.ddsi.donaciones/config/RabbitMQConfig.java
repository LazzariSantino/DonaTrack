package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeEntrada;
import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeSalida;
import ar.edu.utn.frba.ddsi.common.mensajeria.ColaDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.ManejadoresDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.ProcesadorDeEntrada;
import ar.edu.utn.frba.ddsi.common.mensajeria.PublicadorConfirmado;
import ar.edu.utn.frba.ddsi.common.mensajeria.ReceptorDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.RelayDeSalida;
import ar.edu.utn.frba.ddsi.common.mensajeria.TopologiaDeEventos;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaCanceladaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaDevueltaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaPlanificadaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mensajeria.MensajeEntranteDeDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mensajeria.MensajeSalienteDeDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.services.impl.SincronizacionConLogistica;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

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
    public BandejaDeSalida<MensajeSalienteDeDonaciones> bandejaDeSalida(
            MessageConverter messageConverter,
            @Value("${donatrack.mensajeria.retencion:P7D}") Duration retencion) {
        return new BandejaDeSalida<>(MensajeSalienteDeDonaciones.class, MensajeSalienteDeDonaciones::new,
                messageConverter, retencion);
    }

    @Bean
    public PublicadorConfirmado publicadorConfirmado(RabbitTemplate rabbitTemplate,
                                                     @Value("${donatrack.mensajeria.espera-de-confirmacion:PT5S}") Duration espera) {
        return new PublicadorConfirmado(rabbitTemplate, espera);
    }

    @Bean
    public RelayDeSalida relayDeSalida(BandejaDeSalida<MensajeSalienteDeDonaciones> bandejaDeSalida,
                                       PublicadorConfirmado publicadorConfirmado) {
        return new RelayDeSalida(bandejaDeSalida, publicadorConfirmado);
    }

    @Bean
    public BandejaDeEntrada<MensajeEntranteDeDonaciones> bandejaDeEntrada() {
        return new BandejaDeEntrada<>(MensajeEntranteDeDonaciones.class, MensajeEntranteDeDonaciones::new);
    }

    @Bean
    public ManejadoresDeEventos manejadoresDeEventos(SincronizacionConLogistica sincronizacion) {
        return new ManejadoresDeEventos()
                .enTransaccion(ColaDeEventos.DONACIONES_ENTREGA_PLANIFICADA, EntregaPlanificadaEvent.class,
                        sincronizacion::entregaPlanificada)
                .enTransaccion(ColaDeEventos.DONACIONES_RUTA_INICIADA, RutaIniciadaEvent.class,
                        sincronizacion::rutaIniciada)
                .enTransaccion(ColaDeEventos.DONACIONES_ENTREGA_EXITOSA, EntregaExitosaEvent.class,
                        sincronizacion::entregaExitosa)
                .enTransaccion(ColaDeEventos.DONACIONES_ENTREGA_FALLIDA, EntregaFallidaEvent.class,
                        sincronizacion::entregaFallida)
                .enTransaccion(ColaDeEventos.DONACIONES_ENTREGA_DEVUELTA, EntregaDevueltaEvent.class,
                        sincronizacion::entregaDevuelta)
                .enTransaccion(ColaDeEventos.DONACIONES_ENTREGA_CANCELADA, EntregaCanceladaEvent.class,
                        sincronizacion::entregaCancelada);
    }

    @Bean
    public ReceptorDeEventos receptorDeEventos(BandejaDeEntrada<MensajeEntranteDeDonaciones> bandejaDeEntrada,
                                               ManejadoresDeEventos manejadoresDeEventos) {
        return new ReceptorDeEventos(bandejaDeEntrada, manejadoresDeEventos);
    }

    @Bean
    public ProcesadorDeEntrada procesadorDeEntrada(
            BandejaDeEntrada<MensajeEntranteDeDonaciones> bandejaDeEntrada,
            ManejadoresDeEventos manejadoresDeEventos,
            MessageConverter messageConverter,
            PlatformTransactionManager transactionManager,
            @Value("${donatrack.mensajeria.inbox.maximo-de-intentos:30}") int maximoDeIntentos,
            @Value("${donatrack.mensajeria.inbox.espera-inicial:PT5S}") Duration esperaInicial,
            @Value("${donatrack.mensajeria.inbox.espera-maxima:PT5M}") Duration esperaMaxima) {
        return new ProcesadorDeEntrada(bandejaDeEntrada, manejadoresDeEventos, messageConverter,
                new TransactionTemplate(transactionManager), maximoDeIntentos, esperaInicial, esperaMaxima);
    }
}
