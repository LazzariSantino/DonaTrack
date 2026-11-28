package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

// Una coincidencia es que dos o más algoritmos propongan la misma necesidad.
class RankingUnAlgoritmoTest {

    private final AlgoritmoAsignacion semantico = new AlgoritmoCompatibilidadSemantica(0.4, 0.4, 0.2);
    private final AlgoritmoAsignacion subatendidos = new AlgoritmoSubatendidos(0.5);
    private final Necesidad frazadas = mock(Necesidad.class);
    private final Necesidad libros = mock(Necesidad.class);

    @Test
    void unSoloAlgoritmoNoEsCoincidencia() {
        ResultadoMatchmaking corrida = new ResultadoMatchmaking(null, OrigenEjecucion.MANUAL, List.of(
                new Ranking(semantico, List.of(score(semantico, frazadas, 0.8), score(semantico, libros, 0.5)))));

        assertFalse(corrida.huboCoincidencias());
        assertTrue(corrida.coincidencias().isEmpty());
        assertEquals(1, corrida.rankingsIndividuales().size());
    }

    @Test
    void dosAlgoritmosQueProponenLoMismoCoinciden() {
        ResultadoMatchmaking corrida = new ResultadoMatchmaking(null, OrigenEjecucion.AUTOMATICO, List.of(
                new Ranking(semantico, List.of(score(semantico, frazadas, 0.8), score(semantico, libros, 0.5))),
                new Ranking(subatendidos, List.of(score(subatendidos, frazadas, 0.6)))));

        assertTrue(corrida.huboCoincidencias());
        assertEquals(1, corrida.coincidencias().size());
        assertSame(frazadas, corrida.coincidencias().getFirst().necesidad());
    }

    @Test
    void dosAlgoritmosQueProponenDistintoNoCoinciden() {
        ResultadoMatchmaking corrida = new ResultadoMatchmaking(null, OrigenEjecucion.AUTOMATICO, List.of(
                new Ranking(semantico, List.of(score(semantico, frazadas, 0.8))),
                new Ranking(subatendidos, List.of(score(subatendidos, libros, 0.6)))));

        assertFalse(corrida.huboCoincidencias());
    }

    private static ScoreNecesidad score(AlgoritmoAsignacion algoritmo, Necesidad necesidad, double valor) {
        return new ScoreNecesidad(algoritmo, necesidad, valor);
    }
}
