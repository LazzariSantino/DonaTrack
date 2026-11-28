package ar.edu.utn.frba.ddsi.donaciones.schedulers;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.OrigenEjecucion;
import ar.edu.utn.frba.ddsi.donaciones.services.MatchmakingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MatchmakingScheduler {
    private static final Logger log = LoggerFactory.getLogger(MatchmakingScheduler.class);

    private final MatchmakingService matchmakingService;

    public MatchmakingScheduler(MatchmakingService matchmakingService) {
        this.matchmakingService = matchmakingService;
    }

    @Scheduled(cron = "${matchmaking.scheduler.cron}", zone = "${matchmaking.scheduler.zone}")
    public void ejecutarMatchmaking() {
        try {
            matchmakingService.ejecutarFiltradorEnSegundoPlano(OrigenEjecucion.AUTOMATICO);
        } catch (Exception e) {
            log.error("Error al lanzar el matchmaking de donaciones", e);
        }
    }
}
