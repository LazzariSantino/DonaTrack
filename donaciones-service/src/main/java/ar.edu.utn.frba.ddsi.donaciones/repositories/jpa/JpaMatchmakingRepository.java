package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.ResultadoMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.repositories.MatchmakingRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaMatchmakingRepository implements MatchmakingRepository {
    private final SpringDataMatchmakingRepository springDataRepository;

    public JpaMatchmakingRepository(SpringDataMatchmakingRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public ResultadoMatchmaking save(ResultadoMatchmaking ejecucion) {
        return springDataRepository.save(ejecucion);
    }

    @Override
    public Optional<ResultadoMatchmaking> findUltimaByDonacion(Donacion donacion) {
        return springDataRepository.findFirstByDonacionOrderByFechaDesc(donacion);
    }
}
