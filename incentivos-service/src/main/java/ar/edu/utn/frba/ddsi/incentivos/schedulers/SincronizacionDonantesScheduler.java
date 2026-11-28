package ar.edu.utn.frba.ddsi.incentivos.schedulers;

import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SincronizacionDonantesScheduler {
    private static final Logger log = LoggerFactory.getLogger(SincronizacionDonantesScheduler.class);

    private final IncentivosService incentivosService;

    public SincronizacionDonantesScheduler(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    @Scheduled(cron = "${incentivos.sincronizacion.cron}", zone = "America/Argentina/Buenos_Aires")
    public void sincronizarDonantes() {
        try {
            incentivosService.sincronizarDonantesNuevos();
        } catch (Exception e) {
            log.error("Error al sincronizar donantes nuevos desde donaciones-service", e);
        }
    }
}
