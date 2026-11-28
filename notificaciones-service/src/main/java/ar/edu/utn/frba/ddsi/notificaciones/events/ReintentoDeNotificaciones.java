package ar.edu.utn.frba.ddsi.notificaciones.events;

import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReintentoDeNotificaciones {
    private static final Logger log = LoggerFactory.getLogger(ReintentoDeNotificaciones.class);

    private final NotificacionService notificacionService;

    public ReintentoDeNotificaciones(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @Scheduled(fixedDelayString = "${donatrack.notificaciones.reintentos.cada}",
            initialDelayString = "${donatrack.notificaciones.reintentos.cada}")
    public void reintentar() {
        int enviadas = notificacionService.reintentarPendientes();
        if (enviadas > 0) {
            log.info("Se reenviaron {} notificaciones que habían fallado.", enviadas);
        }
    }
}
