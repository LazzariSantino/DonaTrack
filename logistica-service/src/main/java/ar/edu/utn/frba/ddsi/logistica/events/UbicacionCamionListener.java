package ar.edu.utn.frba.ddsi.logistica.events;

import ar.edu.utn.frba.ddsi.logistica.events.dto.UbicacionCamionEvent;
import ar.edu.utn.frba.ddsi.logistica.services.CamionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class UbicacionCamionListener {

    private static final Logger log = LoggerFactory.getLogger(UbicacionCamionListener.class);

    private final CamionService camionService;

    public UbicacionCamionListener(CamionService camionService) {
        this.camionService = camionService;
    }

    @RabbitListener(queues = "${donatrack.events.queues.camion-ubicacion}")
    public void onUbicacionCamion(UbicacionCamionEvent event) {
        if (event == null || event.camionId() == null) {
            log.warn("UbicacionCamionEvent recibido sin camionId, se ignora");
            return;
        }
        try {
            camionService.procesarUbicacion(event);
        } catch (IllegalArgumentException e) {
            log.warn("Ubicación inválida para camionId={}: {}", event.camionId(), e.getMessage());
        } catch (Exception e) {
            log.error("Error inesperado procesando ubicación de camionId={}: {}", event.camionId(), e.getMessage(), e);
        }
    }
}
