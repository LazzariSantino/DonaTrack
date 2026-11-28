package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DonanteRepository {
    List<Donante> findAll();

    Optional<Donante> findById(Long id);

    Optional<Donante> findByIdExterno(Long idExterno);

    Donante save(Donante donante);

    List<Donante> saveAll(List<Donante> donantes);

    void delete(Donante donante);

    List<Donante> findAllConRacha();

    List<Donante> findAllConMisionEnCurso(Mision mision);

    Optional<LocalDateTime> findUltimaFechaDeAlta();
}
