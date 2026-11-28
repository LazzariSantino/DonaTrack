package ar.edu.utn.frba.ddsi.notificaciones.config;

import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeEntrada;
import ar.edu.utn.frba.ddsi.common.mensajeria.ColaDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.ManejadoresDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.ProcesadorDeEntrada;
import ar.edu.utn.frba.ddsi.common.mensajeria.ReceptorDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.TopologiaDeEventos;
import ar.edu.utn.frba.ddsi.notificaciones.events.NotificacionListener;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CambioCategoriaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CargaRegistradaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonacionAsignadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteImportadoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteInactivoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.MisionCompletadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.mensajeria.MensajeEntranteDeNotificaciones;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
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

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public BandejaDeEntrada<MensajeEntranteDeNotificaciones> bandejaDeEntrada() {
        return new BandejaDeEntrada<>(MensajeEntranteDeNotificaciones.class, MensajeEntranteDeNotificaciones::new);
    }

    @Bean
    public ManejadoresDeEventos manejadoresDeEventos(NotificacionListener listener) {
        return new ManejadoresDeEventos()
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_DONACION_ASIGNADA, DonacionAsignadaEvent.class,
                        listener::onDonacionAsignada)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_DONANTE_INACTIVO, DonanteInactivoEvent.class,
                        listener::onDonanteInactivo)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_DONANTE_IMPORTADO, DonanteImportadoEvent.class,
                        listener::onDonanteImportado)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_CARGA_REGISTRADA, CargaRegistradaEvent.class,
                        listener::onCargaRegistrada)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_MISION_COMPLETADA, MisionCompletadaEvent.class,
                        listener::onMisionCompletada)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_CAMBIO_CATEGORIA, CambioCategoriaEvent.class,
                        listener::onCategoriaCambiada)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_RUTA_INICIADA, RutaIniciadaEvent.class,
                        listener::onRutaIniciada)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_ENTREGA_EXITOSA, EntregaExitosaEvent.class,
                        listener::onEntregaExitosa)
                .sinTransaccion(ColaDeEventos.NOTIFICACIONES_ENTREGA_FALLIDA, EntregaFallidaEvent.class,
                        listener::onEntregaFallida);
    }

    @Bean
    public ReceptorDeEventos receptorDeEventos(BandejaDeEntrada<MensajeEntranteDeNotificaciones> bandejaDeEntrada,
                                               ManejadoresDeEventos manejadoresDeEventos) {
        return new ReceptorDeEventos(bandejaDeEntrada, manejadoresDeEventos);
    }

    @Bean
    public ProcesadorDeEntrada procesadorDeEntrada(
            BandejaDeEntrada<MensajeEntranteDeNotificaciones> bandejaDeEntrada,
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
