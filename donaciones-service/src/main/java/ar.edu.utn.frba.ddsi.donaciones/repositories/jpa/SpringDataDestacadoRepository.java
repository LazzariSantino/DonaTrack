package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.portada.Destacado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataDestacadoRepository extends JpaRepository<Destacado, Long> {
    List<Destacado> findAllByOrderByFechaDestacadoDesc();

    boolean existsByDonacionId(Long donacionId);
}
