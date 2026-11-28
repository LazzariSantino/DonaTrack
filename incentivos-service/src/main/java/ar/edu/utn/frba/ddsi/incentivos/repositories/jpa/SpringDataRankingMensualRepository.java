package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking.RankingMensual;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface SpringDataRankingMensualRepository extends JpaRepository<RankingMensual, Long> {
    Optional<RankingMensual> findByPeriodo(YearMonth periodo);

    @Query("SELECT r.periodo FROM RankingMensual r ORDER BY r.periodo DESC")
    List<YearMonth> findPeriodosDisponibles();

    @Query("""
           SELECT p.puesto FROM RankingMensual r JOIN r.posiciones p
            WHERE p.donante.id = :donanteId AND r.periodo = :periodo
           """)
    Optional<Integer> findPuestoDe(@Param("donanteId") Long donanteId,
                                   @Param("periodo") YearMonth periodo);

    @Query("""
           SELECT MIN(p.puesto) FROM RankingMensual r JOIN r.posiciones p
            WHERE p.donante.id = :donanteId
           """)
    Optional<Integer> findMejorPuestoHistorico(@Param("donanteId") Long donanteId);
}
