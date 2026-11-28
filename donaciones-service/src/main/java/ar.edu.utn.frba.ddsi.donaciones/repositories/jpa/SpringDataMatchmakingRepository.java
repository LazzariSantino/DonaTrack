package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.ResultadoMatchmaking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataMatchmakingRepository extends JpaRepository<ResultadoMatchmaking, Long> {
    // La tabla guarda todas las corridas, así que la vigente es la más reciente.
    Optional<ResultadoMatchmaking> findFirstByDonacionOrderByFechaDesc(Donacion donacion);
}
