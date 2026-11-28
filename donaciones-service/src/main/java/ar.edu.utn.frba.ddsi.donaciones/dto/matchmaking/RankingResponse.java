package ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking;

import java.util.List;

public record RankingResponse(
        boolean huboCoincidencias,
        List<NecesidadRankingResponse> coincidencias,
        List<RankingIndividualResponse> rankingsIndividuales) {
}
