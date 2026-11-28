package ar.edu.utn.frba.ddsi.donaciones.schedulers;

import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InactividadDonanteScheduler {
    private static final Logger log = LoggerFactory.getLogger(InactividadDonanteScheduler.class);

    private final DonanteService donanteService;

    public InactividadDonanteScheduler(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    // Horario de baja carga. Para la demo se puede acortar con INACTIVIDAD_CRON (por ejemplo,
    // cada dos minutos: 0 */2 * * * *) o disparar a mano desde Notificaciones del admin.
    @Scheduled(cron = "${INACTIVIDAD_CRON:0 0 3 * * *}", zone = "${INACTIVIDAD_CRON_ZONA:America/Argentina/Buenos_Aires}")
    public void ejecutarControlInactividad() {
        try {
            int avisados = donanteService.verificarInactividadDonante();
            log.info("Control de inactividad: se avisó a {} donantes", avisados);
        } catch (Exception e) {
            log.error("Error al ejecutar el control de inactividad de donantes", e);
        }
    }
}
