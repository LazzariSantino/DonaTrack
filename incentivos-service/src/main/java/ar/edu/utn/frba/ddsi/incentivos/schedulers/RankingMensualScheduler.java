package ar.edu.utn.frba.ddsi.incentivos.schedulers;

import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
public class RankingMensualScheduler {
    private static final Logger log = LoggerFactory.getLogger(RankingMensualScheduler.class);

    private final IncentivosService incentivosService;

    public RankingMensualScheduler(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    @Scheduled(cron = "${incentivos.ranking.cron}", zone = "America/Argentina/Buenos_Aires")
    public void generarRankingMensual() {
        try {
            incentivosService.generarRankingMensual(YearMonth.now().minusMonths(1));
        } catch (Exception e) {
            log.error("Error al generar el ranking mensual", e);
        }
    }
}
