package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingIndividualResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.OrigenEjecucion;

public interface MatchmakingService {
    // Corre en el executor del matchmaking y vuelve enseguida. Devuelve false si ya había
    // una corrida en curso, que es la que va a dejar los rankings al día.
    boolean ejecutarFiltradorEnSegundoPlano(OrigenEjecucion origen);

    boolean estaEnCurso();

    void ejecutarFiltrador(OrigenEjecucion origen);

    RankingResponse calcularRanking(Long donacionId);

    RankingResponse getRankingAsignacion(Long donacionId);

    RankingIndividualResponse ejecutarAlgoritmoAsignacion(Long donacionId, Long algoritmoId);

    boolean rankingProponeLaNecesidad(Long donacionId, Long necesidadId);

    ParametrosMatchmaking parametros();

    ParametrosMatchmaking actualizarParametros(ParametrosMatchmaking parametros);
}
