package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataCargaDonacionRepository extends JpaRepository<CargaDonacion, Long> {
    boolean existsByIdExterno(Long idExterno);
}
