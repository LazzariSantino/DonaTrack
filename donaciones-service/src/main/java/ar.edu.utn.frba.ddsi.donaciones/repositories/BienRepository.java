package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;

import java.util.Optional;

public interface BienRepository {
    Optional<Bien> findByDescripcionAndSubcategoria(String descripcion, Subcategoria subcategoria);

    Bien save(Bien bien);
}
