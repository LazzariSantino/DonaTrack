package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSubcategoriaRepository extends JpaRepository<Subcategoria, Long> {
    boolean existsByNombreAndCategoriaId(String nombre, Long categoriaId);
}
