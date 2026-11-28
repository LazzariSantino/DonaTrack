package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository {

    Optional<Categoria> findById(Long id);

    List<Categoria> findAll();

    boolean existsByNombre(String nombre);

    Categoria save(Categoria categoria);

}
