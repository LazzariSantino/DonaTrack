package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import java.util.List;

public record Ranking(
        AlgoritmoAsignacion algoritmo,
        List<ScoreNecesidad> scores) {
}