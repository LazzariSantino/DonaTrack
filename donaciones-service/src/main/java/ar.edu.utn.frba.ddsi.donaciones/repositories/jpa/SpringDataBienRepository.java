package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataBienRepository extends JpaRepository<Bien, Long> {
    Optional<Bien> findByDescripcionAndSubcategoria(String descripcion, Subcategoria subcategoria);
}
