package ar.edu.utn.frba.ddsi.incentivos.config;

import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeEntrada;
import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeSalida;
import ar.edu.utn.frba.ddsi.common.mensajeria.ColaDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.ManejadoresDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.ProcesadorDeEntrada;
import ar.edu.utn.frba.ddsi.common.mensajeria.PublicadorConfirmado;
import ar.edu.utn.frba.ddsi.common.mensajeria.ReceptorDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.RelayDeSalida;
import ar.edu.utn.frba.ddsi.common.mensajeria.TopologiaDeEventos;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.DonacionRecibidaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donante.DonanteDadoDeBajaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donante.DonanteRegistradoEvent;
import ar.edu.utn.frba.ddsi.incentivos.events.DonacionesListener;
import ar.edu.utn.frba.ddsi.incentivos.events.DonanteDadoDeBajaListener;
import ar.edu.utn.frba.ddsi.incentivos.events.DonanteRegistradoListener;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mensajeria.MensajeEntranteDeIncentivos;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mensajeria.MensajeSalienteDeIncentivos;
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
    public BandejaDeSalida<MensajeSalienteDeIncentivos> bandejaDeSalida(
            MessageConverter messageConverter,
            @Value("${donatrack.mensajeria.retencion:P7D}") Duration retencion) {
        return new BandejaDeSalida<>(MensajeSalienteDeIncentivos.class, MensajeSalienteDeIncentivos::new,
                messageConverter, retencion);
    }

    @Bean
    public PublicadorConfirmado publicadorConfirmado(RabbitTemplate rabbitTemplate,
                                                     @Value("${donatrack.mensajeria.espera-de-confirmacion:PT5S}") Duration espera) {
        return new PublicadorConfirmado(rabbitTemplate, espera);
    }

    @Bean
    public RelayDeSalida relayDeSalida(BandejaDeSalida<MensajeSalienteDeIncentivos> bandejaDeSalida,
                                       PublicadorConfirmado publicadorConfirmado) {
        return new RelayDeSalida(bandejaDeSalida, publicadorConfirmado);
    }

    @Bean
    public BandejaDeEntrada<MensajeEntranteDeIncentivos> bandejaDeEntrada() {
        return new BandejaDeEntrada<>(MensajeEntranteDeIncentivos.class, MensajeEntranteDeIncentivos::new);
    }

    @Bean
    public ManejadoresDeEventos manejadoresDeEventos(DonanteRegistradoListener altas,
                                                     DonanteDadoDeBajaListener bajas,
                                                     DonacionesListener donaciones) {
        return new ManejadoresDeEventos()
                .enTransaccion(ColaDeEventos.INCENTIVOS_DONANTE_REGISTRADO, DonanteRegistradoEvent.class,
                        altas::onDonanteRegistrado)
                .enTransaccion(ColaDeEventos.INCENTIVOS_DONANTE_DADO_DE_BAJA, DonanteDadoDeBajaEvent.class,
                        bajas::onDonanteDadoDeBaja)
                .enTransaccion(ColaDeEventos.INCENTIVOS_CARGA_REGISTRADA, CargaDonacionRegistradaEvent.class,
                        donaciones::onCargaRegistrada)
                .enTransaccion(ColaDeEventos.INCENTIVOS_DONACION_RECIBIDA, DonacionRecibidaEvent.class,
                        donaciones::onDonacionRecibida);
    }

    @Bean
    public ReceptorDeEventos receptorDeEventos(BandejaDeEntrada<MensajeEntranteDeIncentivos> bandejaDeEntrada,
                                               ManejadoresDeEventos manejadoresDeEventos) {
        return new ReceptorDeEventos(bandejaDeEntrada, manejadoresDeEventos);
    }

    @Bean
    public ProcesadorDeEntrada procesadorDeEntrada(
            BandejaDeEntrada<MensajeEntranteDeIncentivos> bandejaDeEntrada,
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
