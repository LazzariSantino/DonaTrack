package ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking;

import java.util.List;

public record RankingIndividualResponse(
        Long algoritmoId,
        String nombre,
        String descripcion,
        List<NecesidadRankingResponse> posiciones) {
}
