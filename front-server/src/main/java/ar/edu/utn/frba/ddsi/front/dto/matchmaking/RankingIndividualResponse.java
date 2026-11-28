package ar.edu.utn.frba.ddsi.front.dto.matchmaking;

import java.util.List;

public record RankingIndividualResponse(Long algoritmoId, String nombre, String descripcion,
                                        List<NecesidadRankingResponse> posiciones) {
}
