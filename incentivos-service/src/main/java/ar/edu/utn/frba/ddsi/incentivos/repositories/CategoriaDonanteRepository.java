package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;

import java.util.List;
import java.util.Optional;

public interface CategoriaDonanteRepository {
    List<CategoriaDonante> findAll();

    Optional<CategoriaDonante> findById(Long id);

    // Las que ninguna otra apunta como próxima.
    List<CategoriaDonante> findCategoriasIniciales();

    CategoriaDonante save(CategoriaDonante categoria);
    void flush();
}
