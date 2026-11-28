package ar.edu.utn.frba.ddsi.notificaciones.events;

import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CambioCategoriaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonacionAsignadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CargaRegistradaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteImportadoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteInactivoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.MisionCompletadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class NotificacionListener {

    private static final Logger log = LoggerFactory.getLogger(NotificacionListener.class);

    private final NotificacionService notificacionService;

    public NotificacionListener(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    public void onDonacionAsignada(DonacionAsignadaEvent event) {
        if (event == null || event.idDonacion() == null) {
            log.warn("DonacionAsignadaEvent recibido nulo o sin ID válido. Se descarta.");
            return;
        }

        log.info("Evento DonacionAsignada recibido para procesamiento distribuido. donacionId={}", event.idDonacion());

        this.procesarNotificacionDonacionAsignada(event, false);
        this.procesarNotificacionDonacionAsignada(event, true);
    }

    public void onDonanteInactivo(DonanteInactivoEvent event) {
        if (event == null || event.idDonante() == null) {
            log.warn("DonanteInactivo recibido sin idDonante, se ignora.");
            return;
        }
        log.info("Procesando DonanteInactivo donanteId={} con {} días", event.idDonante(), event.diasInactivo());

        try {
            notificacionService.procesarDonanteInactivo(new DonanteInactivoEvent(
                    event.idDonante(), event.medioContacto(), event.valorContacto(), event.diasInactivo()
            ));
        } catch (BusinessException ex) {
            log.warn("No se pudo procesar la inactividad. donanteId={}", event.idDonante(), ex);
        }
    }

    public void onCargaRegistrada(CargaRegistradaEvent event) {
        if (event == null || event.donanteId() == null) {
            log.warn("CargaRegistrada recibida sin donanteId, se ignora.");
            return;
        }
        log.info("Procesando CargaRegistrada cargaId={} donanteId={}", event.cargaId(), event.donanteId());
        try {
            notificacionService.procesarLoteRecibido(event);
        } catch (BusinessException ex) {
            log.warn("No se pudo avisar al donante que recibimos su donación. donanteId={}", event.donanteId(), ex);
        }
    }

    public void onDonanteImportado(DonanteImportadoEvent event) {
        if (event == null || event.idDonante() == null) {
            log.warn("DonanteImportado recibido sin idDonante, se ignora.");
            return;
        }
        log.info("Procesando DonanteImportado donanteId={}", event.idDonante());
        try {
            notificacionService.procesarDonanteImportado(event);
        } catch (BusinessException ex) {
            log.warn("No se pudo enviar la invitación a crear la cuenta. donanteId={}", event.idDonante(), ex);
        }
    }

    private void procesarNotificacionDonacionAsignada(DonacionAsignadaEvent evento, boolean esParaEntidad) {
        String tipoDestinatario = esParaEntidad ? "ENTIDAD" : "DONANTE";
        try {
            notificacionService.procesarDonacionAsignada(evento, esParaEntidad);
            log.info("Notificación de asignación despachada con éxito. donacionId={} destinatario={}",
                    evento.idDonacion(), tipoDestinatario);
        } catch (BusinessException ex) {
            log.warn("No se pudo enviar la notificación de asignación. donacionId={} destinatario={}",
                    evento.idDonacion(), tipoDestinatario, ex);
        }
    }

    public void onMisionCompletada(MisionCompletadaEvent event) {
        if (event == null || event.idDonante() == null) {
            log.warn("MisionCompletadaEvent recibido nulo o sin ID válido. Se descarta.");
            return;
        }
        log.info("Procesando MisionCompletada donanteId={} misionId={}", event.idDonante(), event.idMision());
        try {
            notificacionService.procesarMisionCompletada(event);
        } catch (BusinessException ex) {
            log.warn("No se pudo enviar la notificación de misión completada. donanteId={}", event.idDonante(), ex);
        }
    }

    public void onCategoriaCambiada(CambioCategoriaEvent event) {
        if (event == null || event.idDonante() == null) {
            log.warn("CambioCategoriaEvent recibido nulo o sin ID válido. Se descarta.");
            return;
        }
        log.info("Procesando CambioCategoria donanteId={} de {} a {}",
                event.idDonante(), event.nombreCategoriaAnterior(), event.nombreCategoriaNueva());
        try {
            notificacionService.procesarCambioCategoria(event);
        } catch (BusinessException ex) {
            log.warn("No se pudo enviar la notificación de cambio de categoría. donanteId={}", event.idDonante(), ex);
        }
    }

    public void onRutaIniciada(RutaIniciadaEvent event) {

        if (event == null || event.idRuta() == null) {
            log.warn("RutaIniciadaEvent recibido vacío o sin ID de ruta, se ignora.");
            return;
        }

        log.info("[EVENTO RECIBIDO] Se inició la Ruta ID: {} del Camión ID: {}",
                event.idRuta(), event.camionId());

        try {
            notificacionService.procesarRutaIniciada(event);

            log.info("Procesamiento de notificaciones finalizado para la ruta {}", event.idRuta());
        } catch (BusinessException e) {
            log.error("Ocurrió un error al procesar las notificaciones de la ruta {}", event.idRuta(), e);
        }
    }

    public void onEntregaExitosa(EntregaExitosaEvent event) {

        if (event == null || event.entregaId() == null) {
            log.warn("EntregaExitosaEvent recibido vacío o sin ID, se ignora.");
            return;
        }

        log.info("[EVENTO RECIBIDO] Se confirmó la entrega ID: {}", event.entregaId());

        try {
            notificacionService.procesarEntregaExitosa(event);
            log.info("Procesamiento de comprobantes finalizado para la entrega {}", event.entregaId());
        } catch (BusinessException e) {
            log.error("Ocurrió un error al procesar las notificaciones de éxito para la entrega {}", event.entregaId(), e);
        }
    }

    public void onEntregaFallida(EntregaFallidaEvent event) {

        if (event == null || event.entregaId() == null) {
            log.warn("EntregaFallidaEvent recibido vacío o sin ID, se ignora.");
            return;
        }

        log.info("[EVENTO RECIBIDO] Falló la entrega ID: {}", event.entregaId());

        try {
            notificacionService.procesarEntregaFallida(event);
            log.info("Procesamiento de notificaciones de entrega fallida finalizado para la entrega {}", event.entregaId());
        } catch (BusinessException e) {
            log.error("Ocurrió un error al procesar las notificaciones de entrega fallida para la entrega {}", event.entregaId(), e);
        }
    }
}