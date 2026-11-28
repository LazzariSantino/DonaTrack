package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

public class ProcesadorDeEntrada {

    private static final Logger log = LoggerFactory.getLogger(ProcesadorDeEntrada.class);
    private static final int MENSAJES_POR_VUELTA = 50;

    private final BandejaDeEntrada<? extends MensajeEntrante> bandeja;
    private final ManejadoresDeEventos manejadores;
    private final MessageConverter conversor;
    private final TransactionTemplate transaccion;
    private final int maximoDeIntentos;
    private final Duration esperaInicial;
    private final Duration esperaMaxima;

    public ProcesadorDeEntrada(BandejaDeEntrada<? extends MensajeEntrante> bandeja, ManejadoresDeEventos manejadores,
                               MessageConverter conversor, TransactionTemplate transaccion,
                               int maximoDeIntentos, Duration esperaInicial, Duration esperaMaxima) {
        this.bandeja = bandeja;
        this.manejadores = manejadores;
        this.conversor = conversor;
        this.transaccion = transaccion;
        this.maximoDeIntentos = maximoDeIntentos;
        this.esperaInicial = esperaInicial;
        this.esperaMaxima = esperaMaxima;
    }

    @Scheduled(fixedDelayString = "${donatrack.mensajeria.inbox-ms:1000}",
            initialDelayString = "${donatrack.mensajeria.inbox-inicio-ms:5000}")
    public void procesarPendientes() {
        boolean vueltaLlena;
        do {
            vueltaLlena = this.procesarUnaVuelta();
        } while (vueltaLlena);
    }

    private boolean procesarUnaVuelta() {
        List<? extends MensajeEntrante> pendientes;
        try {
            pendientes = bandeja.pendientes(MENSAJES_POR_VUELTA);
        } catch (RuntimeException e) {
            log.warn("No se pudo leer la bandeja de entrada: {}", e.getMessage());
            return false;
        }
        pendientes.forEach(this::procesar);
        return pendientes.size() == MENSAJES_POR_VUELTA;
    }

    void procesar(MensajeEntrante mensaje) {
        ManejadorDeEvento<?> manejador = manejadores.para(mensaje.getCola());
        if (manejador == null) {
            bandeja.registrarFallo(mensaje.getId(), "No hay quién procese la cola " + mensaje.getCola(), Duration.ZERO, true);
            return;
        }
        try {
            Object evento = this.convertir(mensaje, manejador.tipo());
            if (manejador.transaccional()) {
                transaccion.executeWithoutResult(estado -> {
                    manejador.ejecutar(evento);
                    bandeja.marcarProcesado(mensaje.getId());
                });
            } else {
                manejador.ejecutar(evento);
                bandeja.marcarProcesado(mensaje.getId());
            }
        } catch (RuntimeException e) {
            int intento = mensaje.getIntentos() + 1;
            boolean definitivo = intento >= maximoDeIntentos;
            Duration espera = this.esperaPara(intento);
            String error = e.getClass().getSimpleName() + ": " + e.getMessage();
            if (definitivo) {
                log.error("El mensaje {} de {} falló {} veces y queda FALLIDO para revisarlo: {}",
                        mensaje.getIdMensaje(), mensaje.getCola(), intento, error, e);
            } else {
                log.warn("El mensaje {} de {} falló (intento {}), se reintenta en {} s: {}",
                        mensaje.getIdMensaje(), mensaje.getCola(), intento, espera.toSeconds(), error);
            }
            bandeja.registrarFallo(mensaje.getId(), error, espera, definitivo);
        }
    }

    private Object convertir(MensajeEntrante mensaje, Class<?> tipo) {
        MessageProperties propiedades = new MessageProperties();
        propiedades.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        propiedades.setContentEncoding(StandardCharsets.UTF_8.name());
        if (mensaje.getTipo() != null) {
            propiedades.setHeader(MensajeDeEvento.ENCABEZADO_DE_TIPO, mensaje.getTipo());
        }
        propiedades.setInferredArgumentType(tipo);
        return conversor.fromMessage(new Message(mensaje.getCuerpo().getBytes(StandardCharsets.UTF_8), propiedades));
    }

    private Duration esperaPara(int intento) {
        long factor = 1L << Math.min(intento - 1, 20);
        Duration espera = esperaInicial.multipliedBy(factor);
        return espera.compareTo(esperaMaxima) > 0 ? esperaMaxima : espera;
    }
}
