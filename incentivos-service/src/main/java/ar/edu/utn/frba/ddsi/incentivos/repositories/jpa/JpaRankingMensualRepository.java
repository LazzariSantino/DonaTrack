package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking.RankingMensual;
import ar.edu.utn.frba.ddsi.incentivos.repositories.RankingMensualRepository;
import org.springframework.stereotype.Repository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Repository
public class JpaRankingMensualRepository implements RankingMensualRepository {
    private final SpringDataRankingMensualRepository springDataRepository;

    public JpaRankingMensualRepository(SpringDataRankingMensualRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public RankingMensual save(RankingMensual rankingMensual) {
        return springDataRepository.save(rankingMensual);
    }

    @Override
    public void delete(RankingMensual rankingMensual) {
        springDataRepository.delete(rankingMensual);
        // Sin el flush, Hibernate inserta el ranking nuevo antes de borrar el anterior y choca con el período único.
        springDataRepository.flush();
    }

    @Override
    public Optional<RankingMensual> findByPeriodo(YearMonth periodo) {
        return springDataRepository.findByPeriodo(periodo);
    }

    @Override
    public Optional<Integer> findPuestoDe(Long donanteId, YearMonth periodo) {
        return springDataRepository.findPuestoDe(donanteId, periodo);
    }

    @Override
    public Optional<Integer> findMejorPuestoHistorico(Long donanteId) {
        return springDataRepository.findMejorPuestoHistorico(donanteId);
    }

    @Override
    public List<YearMonth> findPeriodosDisponibles() {
        return springDataRepository.findPeriodosDisponibles();
    }
}
