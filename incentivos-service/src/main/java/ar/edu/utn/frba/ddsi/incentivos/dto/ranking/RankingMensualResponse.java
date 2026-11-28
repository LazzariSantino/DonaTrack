package ar.edu.utn.frba.ddsi.incentivos.dto.ranking;

import java.time.LocalDateTime;
import java.util.List;

public record RankingMensualResponse(
        String periodo,
        LocalDateTime generadoEn,
        List<PosicionRankingResponse> posiciones) {

    public List<PosicionRankingResponse> podio() {
        return posiciones.stream().limit(3).toList();
    }
}
