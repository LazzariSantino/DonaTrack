package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Frecuencia;

import java.util.Optional;

public interface FrecuenciaRepository {
    Optional<Frecuencia> findByNombre(String nombre);

    Frecuencia save(Frecuencia frecuencia);
}
