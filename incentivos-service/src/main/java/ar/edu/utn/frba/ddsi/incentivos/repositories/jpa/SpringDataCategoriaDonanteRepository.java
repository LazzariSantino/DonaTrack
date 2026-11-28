package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SpringDataCategoriaDonanteRepository extends JpaRepository<CategoriaDonante, Long> {
    // La categoría inicial es la única a la que ninguna otra apunta como próxima.
    @Query("""
           SELECT c FROM CategoriaDonante c
            WHERE NOT EXISTS (SELECT 1 FROM CategoriaDonante otra WHERE otra.proximaCategoria = c)
           """)
    List<CategoriaDonante> findCategoriasIniciales();
}
