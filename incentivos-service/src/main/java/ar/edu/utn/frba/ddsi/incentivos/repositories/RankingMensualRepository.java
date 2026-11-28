package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking.RankingMensual;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface RankingMensualRepository {
    RankingMensual save(RankingMensual rankingMensual);

    void delete(RankingMensual rankingMensual);

    Optional<RankingMensual> findByPeriodo(YearMonth periodo);

    Optional<Integer> findPuestoDe(Long donanteId, YearMonth periodo);

    Optional<Integer> findMejorPuestoHistorico(Long donanteId);

    List<YearMonth> findPeriodosDisponibles();
}
