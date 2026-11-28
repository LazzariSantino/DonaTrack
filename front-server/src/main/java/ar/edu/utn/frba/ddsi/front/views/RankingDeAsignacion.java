package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.matchmaking.NecesidadRankingResponse;
import ar.edu.utn.frba.ddsi.front.dto.matchmaking.RankingIndividualResponse;
import ar.edu.utn.frba.ddsi.front.dto.matchmaking.RankingResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

// Cada posición del ranking ya trae la entidad y el tipo de la necesidad, así que no hace
// falta pedir todas las necesidades para mostrarlo.
public record RankingDeAsignacion(RankingResponse ranking, Map<Long, NecesidadRankingResponse> necesidadesPorId) {

    public static RankingDeAsignacion de(RankingResponse ranking) {
        Map<Long, NecesidadRankingResponse> porId = new HashMap<>();
        Stream.concat(
                        ranking.coincidencias() == null ? Stream.empty() : ranking.coincidencias().stream(),
                        ranking.rankingsIndividuales() == null ? Stream.empty()
                                : ranking.rankingsIndividuales().stream()
                                .filter(r -> r.posiciones() != null)
                                .flatMap(r -> r.posiciones().stream()))
                .forEach(n -> porId.putIfAbsent(n.idNecesidad(), n));
        return new RankingDeAsignacion(ranking, porId);
    }

    public List<RankingIndividualResponse> algoritmos() {
        return ranking.rankingsIndividuales() == null ? List.of() : ranking.rankingsIndividuales();
    }

    public boolean hayCandidatas() {
        return this.algoritmos().stream().anyMatch(a -> a.posiciones() != null && !a.posiciones().isEmpty());
    }

    public boolean huboCoincidencias() {
        return ranking.huboCoincidencias();
    }

    public boolean corrioUnSoloAlgoritmo() {
        return this.algoritmos().size() == 1;
    }

    public boolean esCoincidencia(Long idNecesidad) {
        return ranking.coincidencias() != null
                && ranking.coincidencias().stream().anyMatch(c -> c.idNecesidad().equals(idNecesidad));
    }

    public Long sugerida() {
        if (ranking.coincidencias() != null && !ranking.coincidencias().isEmpty()) {
            return ranking.coincidencias().getFirst().idNecesidad();
        }
        return this.algoritmos().stream()
                .map(RankingIndividualResponse::posiciones)
                .filter(posiciones -> posiciones != null && !posiciones.isEmpty())
                .map(posiciones -> posiciones.getFirst().idNecesidad())
                .findFirst()
                .orElse(null);
    }

    public String entidadDe(Long idNecesidad) {
        NecesidadRankingResponse necesidad = necesidadesPorId.get(idNecesidad);
        return necesidad == null || necesidad.razonSocialEntidad() == null
                ? "—" : necesidad.razonSocialEntidad();
    }

    public String entidadSugerida() {
        Long sugerida = this.sugerida();
        return sugerida == null ? "—" : this.entidadDe(sugerida);
    }

    public String necesidadEnPalabras(Long idNecesidad) {
        NecesidadRankingResponse necesidad = necesidadesPorId.get(idNecesidad);
        if (necesidad == null) {
            return "—";
        }
        String tipo = necesidad.tipoNecesidad() == null ? "" : " · " + necesidad.tipoNecesidad().toLowerCase(Locale.ROOT);
        return (necesidad.subcategoria() == null ? "—" : necesidad.subcategoria()) + tipo;
    }
}
