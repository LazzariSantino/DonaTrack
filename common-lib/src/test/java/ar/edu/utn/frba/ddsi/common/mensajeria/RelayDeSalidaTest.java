package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

class RelayDeSalidaTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final BandejaEnMemoria bandeja = new BandejaEnMemoria();
    private final RelayDeSalida relay = new RelayDeSalida(bandeja,
            new PublicadorConfirmado(rabbitTemplate, Duration.ofMillis(300)));
    private final List<CorrelationData> enviados = new ArrayList<>();

    @Test
    void mandaLaVueltaEnteraYDespuesEsperaLasConfirmaciones() {
        bandeja.cargar(3);
        this.alEnviar((correlacion, numero) -> {
            if (numero == 3) {
                enviados.forEach(enviado -> enviado.getFuture().complete(new CorrelationData.Confirm(true, null)));
            }
        });

        relay.publicarPendientes();

        assertEquals(List.of("m1", "m2", "m3"), bandeja.publicados);
        assertEquals(List.of(), bandeja.fallidos);
    }

    @Test
    void siLaVueltaSaleLlenaSigueConLaSiguienteSinEsperar() {
        bandeja.cargar(250);
        this.alEnviar((correlacion, numero) -> correlacion.getFuture().complete(new CorrelationData.Confirm(true, null)));

        relay.publicarPendientes();

        assertEquals(250, bandeja.publicados.size());
        assertEquals("m250", bandeja.publicados.getLast());
    }

    @Test
    void siFallaEnUnaVueltaLlenaNoSigueConLaSiguiente() {
        bandeja.cargar(250);
        this.alEnviar((correlacion, numero) ->
                correlacion.getFuture().complete(new CorrelationData.Confirm(numero != 150, numero == 150 ? "nack" : null)));

        relay.publicarPendientes();

        assertEquals(149, bandeja.publicados.size());
        assertEquals(List.of("m150"), bandeja.fallidos);
    }

    @Test
    void siRabbitRechazaUnoQuedanPublicadosSoloLosAnterioresYElRestoSeReintenta() {
        bandeja.cargar(3);
        this.alEnviar((correlacion, numero) ->
                correlacion.getFuture().complete(new CorrelationData.Confirm(numero != 2, numero == 2 ? "nack" : null)));

        relay.publicarPendientes();

        assertEquals(List.of("m1"), bandeja.publicados);
        assertEquals(List.of("m2"), bandeja.fallidos);
    }

    @Test
    void siSeCortaLaConexionAlEnviarSeConfirmaLoQueYaSalio() {
        bandeja.cargar(3);
        this.alEnviar((correlacion, numero) -> {
            if (numero == 3) {
                throw new AmqpConnectException(new ConnectException("sin broker"));
            }
            correlacion.getFuture().complete(new CorrelationData.Confirm(true, null));
        });

        relay.publicarPendientes();

        assertEquals(List.of("m1", "m2"), bandeja.publicados);
        assertEquals(List.of("m3"), bandeja.fallidos);
    }

    @Test
    void sinConfirmacionDeRabbitNoSeMarcaNadaComoPublicado() {
        bandeja.cargar(2);
        this.alEnviar((correlacion, numero) -> {
        });

        relay.publicarPendientes();

        assertEquals(List.of(), bandeja.publicados);
        assertEquals(List.of("m1"), bandeja.fallidos);
    }

    private void alEnviar(AlEnviar accion) {
        doAnswer(invocacion -> {
            CorrelationData correlacion = invocacion.getArgument(3);
            enviados.add(correlacion);
            accion.ejecutar(correlacion, enviados.size());
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }

    private interface AlEnviar {
        void ejecutar(CorrelationData correlacion, int numero);
    }

    private static final class BandejaEnMemoria implements FuenteDeMensajesSalientes {
        private final List<MensajeDeEvento> pendientes = new ArrayList<>();
        private final List<String> publicados = new ArrayList<>();
        private final List<String> fallidos = new ArrayList<>();

        void cargar(int cantidad) {
            IntStream.rangeClosed(1, cantidad).forEach(i ->
                    pendientes.add(new MensajeDeEvento("m" + i, "donante.registrado", "Evento", "{}")));
        }

        @Override
        public List<MensajeDeEvento> pendientes(int maximo) {
            return pendientes.stream().filter(mensaje -> !publicados.contains(mensaje.id())).limit(maximo).toList();
        }

        @Override
        public void marcarPublicados(List<MensajeDeEvento> mensajes) {
            mensajes.forEach(mensaje -> publicados.add(mensaje.id()));
        }

        @Override
        public void registrarFallo(MensajeDeEvento mensaje, String error) {
            fallidos.add(mensaje.id());
        }
    }
}
