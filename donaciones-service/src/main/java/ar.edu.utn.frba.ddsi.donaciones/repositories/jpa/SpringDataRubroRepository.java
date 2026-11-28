package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Rubro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataRubroRepository extends JpaRepository<Rubro, Long> {
    Optional<Rubro> findByNombre(String nombre);
}
