package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Rubro;

import java.util.Optional;

public interface RubroRepository {
    Optional<Rubro> findByNombre(String nombre);

    Rubro save(Rubro rubro);
}
