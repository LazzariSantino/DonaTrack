package ar.edu.utn.frba.ddsi.incentivos.schedulers;

import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RachaScheduler {
    private static final Logger log = LoggerFactory.getLogger(RachaScheduler.class);

    private final IncentivosService incentivosService;

    public RachaScheduler(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    @Scheduled(cron = "${incentivos.racha.cron}", zone = "America/Argentina/Buenos_Aires")
    public void procesarRachasMensuales() {
        try {
            incentivosService.evaluarRachaPorPasoDelTiempo();
        } catch (Exception e) {
            log.error("Error al procesar las rachas mensuales", e);
        }
    }
}
