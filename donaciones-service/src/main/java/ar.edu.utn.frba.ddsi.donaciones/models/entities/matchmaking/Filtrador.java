package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import lombok.Getter;

import java.util.List;

public class Filtrador {
    @Getter
    private final List<AlgoritmoAsignacion> algoritmos;

    public Filtrador(List<AlgoritmoAsignacion> algoritmos) {
        this.algoritmos = algoritmos;
    }

    // Los rankings de cada algoritmo se conservan siempre, haya coincidencias o no: son
    // la evidencia de por qué se eligió una necesidad, y la intersección se deriva de
    // ellos. Antes se descartaban justo cuando el matchmaking encontraba coincidencias.
    public ResultadoMatchmaking filtrarResultados(Donacion donacion, List<Necesidad> necesidades, OrigenEjecucion origen) {
        if (necesidades.isEmpty()) {
            return new ResultadoMatchmaking(donacion, origen, List.of());
        }
        List<Ranking> rankings = algoritmos.stream()
                .map(algoritmo -> algoritmo.obtenerRanking(donacion, necesidades))
                .toList();

        return new ResultadoMatchmaking(donacion, origen, rankings);
    }
}
