package ar.edu.utn.frba.ddsi.donaciones.mappers;

import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.NecesidadRankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingIndividualResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoAsignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.ResultadoMatchmaking;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RankingAsignacionMapper {
    public RankingResponse mapearARankingResponse(ResultadoMatchmaking ejecucion) {
        List<NecesidadRankingResponse> coincidenciasDTO = ejecucion.coincidencias().stream()
                .map(coincidencia -> mapearANecesidadResponse(coincidencia.necesidad(), coincidencia.score()))
                .toList();

        List<RankingIndividualResponse> rankingsDTO = ejecucion.rankingsIndividuales().stream()
                .map(this::mapearARankingIndividual)
                .toList();

        return new RankingResponse(ejecucion.huboCoincidencias(), coincidenciasDTO, rankingsDTO);
    }

    public RankingIndividualResponse mapearARankingIndividual(Ranking ranking) {
        List<NecesidadRankingResponse> posicionesDTO = ranking.scores().stream()
                .map(score -> mapearANecesidadResponse(score.necesidad(), score.score()))
                .toList();

        AlgoritmoAsignacion algoritmo = ranking.algoritmo();
        return new RankingIndividualResponse(algoritmo.getId(), algoritmo.nombre(), algoritmo.descripcion(), posicionesDTO);
    }

    private NecesidadRankingResponse mapearANecesidadResponse(Necesidad necesidad, double score) {
        return new NecesidadRankingResponse(
                necesidad.getId(),
                necesidad.getEntidadNecesitada().getId(),
                necesidad.getEntidadNecesitada().getRazonSocial(),
                necesidad.getSubcategoria().getNombre(),
                necesidad.getTipo().getTipoNombre(),
                score
        );
    }
}
