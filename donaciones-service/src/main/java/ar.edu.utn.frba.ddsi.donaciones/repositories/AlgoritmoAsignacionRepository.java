package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoAsignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoSubatendidos;

import java.util.List;
import java.util.Optional;

public interface AlgoritmoAsignacionRepository {
    List<AlgoritmoAsignacion> findAll();

    Optional<AlgoritmoCompatibilidadSemantica> findCompatibilidadSemantica();

    Optional<AlgoritmoSubatendidos> findSubatendidos();
}
