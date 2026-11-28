package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.ArrayList;
import java.util.List;

public class RelayDeSalida {

    private static final Logger log = LoggerFactory.getLogger(RelayDeSalida.class);
    private static final int MENSAJES_POR_VUELTA = 100;

    private final FuenteDeMensajesSalientes fuente;
    private final PublicadorConfirmado publicador;
    private boolean brokerCaido;

    public RelayDeSalida(FuenteDeMensajesSalientes fuente, PublicadorConfirmado publicador) {
        this.fuente = fuente;
        this.publicador = publicador;
    }

    @Scheduled(fixedDelayString = "${donatrack.mensajeria.relay-ms:1000}",
            initialDelayString = "${donatrack.mensajeria.relay-inicio-ms:5000}")
    public void publicarPendientes() {
        boolean vueltaLlena;
        do {
            vueltaLlena = this.publicarUnaVuelta();
        } while (vueltaLlena);
    }

    private boolean publicarUnaVuelta() {
        List<MensajeDeEvento> pendientes;
        try {
            pendientes = fuente.pendientes(MENSAJES_POR_VUELTA);
        } catch (RuntimeException e) {
            log.warn("No se pudo leer la bandeja de salida: {}", e.getMessage());
            return false;
        }
        List<MensajeDeEvento> publicados = new ArrayList<>();
        try {
            publicarHastaQueFalle(pendientes, publicados);
        } finally {
            fuente.marcarPublicados(publicados);
        }
        return pendientes.size() == MENSAJES_POR_VUELTA && publicados.size() == MENSAJES_POR_VUELTA;
    }

    private void publicarHastaQueFalle(List<MensajeDeEvento> pendientes, List<MensajeDeEvento> publicados) {
        List<CorrelationData> enviados = new ArrayList<>();
        PublicacionFallidaException errorAlEnviar = null;
        for (MensajeDeEvento mensaje : pendientes) {
            try {
                enviados.add(publicador.enviar(mensaje));
            } catch (PublicacionFallidaException e) {
                errorAlEnviar = e;
                break;
            }
        }
        for (int i = 0; i < pendientes.size(); i++) {
            MensajeDeEvento mensaje = pendientes.get(i);
            try {
                if (i == enviados.size()) {
                    throw errorAlEnviar;
                }
                publicador.confirmar(mensaje, enviados.get(i));
            } catch (PublicacionFallidaException e) {
                if (!brokerCaido) {
                    log.warn("RabbitMQ no confirmó el mensaje {} ({}); la bandeja de salida lo reintenta: {}",
                            mensaje.id(), mensaje.routingKey(), e.getMessage());
                }
                brokerCaido = true;
                fuente.registrarFallo(mensaje, e.getMessage());
                return;
            }
            publicados.add(mensaje);
            if (brokerCaido) {
                log.info("RabbitMQ volvió a confirmar mensajes; se publican los que quedaron en la bandeja de salida.");
                brokerCaido = false;
            }
        }
    }
}
