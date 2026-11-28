package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Frecuencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataFrecuenciaRepository extends JpaRepository<Frecuencia, Long> {
    Optional<Frecuencia> findByNombre(String nombre);
}
