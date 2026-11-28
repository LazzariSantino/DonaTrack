package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.DonacionRecibidaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.AnaliticaMensualResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.ranking.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.MetricaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.MisionResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking.PosicionRanking;

import ar.edu.utn.frba.ddsi.incentivos.dto.perfil.PerfilPublicoResponse;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface IncentivosService {
    MetricaResponse getMetricasById(Long donanteId);

    List<MisionResponse> getMisionesCompletadasById(Long donanteId);

    ProgresoCategoriaResponse getMisionesById(Long donanteId);

    List<InsigniaResponse> getInsigniasById(Long donanteId);
    PerfilPublicoResponse getPerfilPublico(Long donanteId);

    List<PosicionRanking> generarRankingMensual(YearMonth periodo);

    Optional<RankingMensualResponse> ultimoRanking();

    List<String> periodosConRanking();

    Optional<RankingMensualResponse> rankingDe(YearMonth periodo);

    List<AnaliticaMensualResponse> historicoDe(Long donanteId, int meses);

    InsigniaResponse cambiarVisibilidadDeInsignia(Long donanteId, Long insigniaId, boolean visible);

    int evaluarRachaPorPasoDelTiempo();

    void registrarDonante(Long idExterno, String nombre);

    void darDeBajaDonante(Long idExterno);

    void sincronizarDonantesNuevos();

    void procesarNuevaDonacion(CargaDonacionRegistradaEvent request);

    void procesarDonacionRecibida(DonacionRecibidaEvent request);
}
