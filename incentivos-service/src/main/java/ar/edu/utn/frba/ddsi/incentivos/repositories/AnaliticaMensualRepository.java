package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.AnaliticaMensual;

import java.time.YearMonth;
import java.util.List;

public interface AnaliticaMensualRepository {
    List<AnaliticaMensual> findConMisionesCompletadasEn(YearMonth periodo);

    List<AnaliticaMensual> findDelDonanteDesde(Long donanteId, YearMonth desde);
}
