package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.AnaliticaMensual;
import ar.edu.utn.frba.ddsi.incentivos.repositories.AnaliticaMensualRepository;
import org.springframework.stereotype.Repository;

import java.time.YearMonth;
import java.util.List;

@Repository
public class JpaAnaliticaMensualRepository implements AnaliticaMensualRepository {
    private final SpringDataAnaliticaMensualRepository springDataRepository;

    public JpaAnaliticaMensualRepository(SpringDataAnaliticaMensualRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<AnaliticaMensual> findConMisionesCompletadasEn(YearMonth periodo) {
        return springDataRepository
                .findByAnioYMesAndMisionesCompletadasGreaterThanOrderByMisionesCompletadasDesc(periodo, 0);
    }

    @Override
    public List<AnaliticaMensual> findDelDonanteDesde(Long donanteId, YearMonth desde) {
        return springDataRepository
                .findByDonanteIdAndAnioYMesGreaterThanEqualOrderByAnioYMesAsc(donanteId, desde);
    }
}
