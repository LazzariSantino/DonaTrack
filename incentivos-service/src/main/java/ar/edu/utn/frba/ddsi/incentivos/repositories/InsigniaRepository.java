package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;

import java.util.List;
import java.util.Optional;

public interface InsigniaRepository {
    List<Insignia> findAll();
    Optional<Insignia> findById(Long id);
    Insignia save(Insignia insignia);
    void delete(Insignia insignia);
    boolean fueGanada(Insignia insignia);
}
