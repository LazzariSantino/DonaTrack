package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;

import java.util.List;
import java.util.Optional;

public interface SubcategoriaRepository {

    Optional<Subcategoria> findById(Long id);

    List<Subcategoria> findAll();

    boolean existsByNombreAndCategoriaId(String nombre, Long categoriaId);

    Subcategoria save(Subcategoria subcategoria);
}
