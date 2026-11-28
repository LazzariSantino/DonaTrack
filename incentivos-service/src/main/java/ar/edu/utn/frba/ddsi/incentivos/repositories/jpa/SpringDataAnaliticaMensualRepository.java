package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.AnaliticaMensual;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.YearMonth;
import java.util.List;

public interface SpringDataAnaliticaMensualRepository extends JpaRepository<AnaliticaMensual, Long> {
    List<AnaliticaMensual> findByAnioYMesAndMisionesCompletadasGreaterThanOrderByMisionesCompletadasDesc(
            YearMonth anioYMes, int minimo);

    List<AnaliticaMensual> findByDonanteIdAndAnioYMesGreaterThanEqualOrderByAnioYMesAsc(
            Long donanteId, YearMonth desde);
}
