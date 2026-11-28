package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.ResultadoMatchmaking;

import java.util.Optional;

public interface MatchmakingRepository {
    // Cada corrida se agrega: la tabla es una bitácora, no el estado vigente.
    ResultadoMatchmaking save(ResultadoMatchmaking ejecucion);

    Optional<ResultadoMatchmaking> findUltimaByDonacion(Donacion donacion);
}
