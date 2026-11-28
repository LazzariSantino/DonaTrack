package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CargaDonacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataCargaDonacionRepository extends JpaRepository<CargaDonacion, Long> {
}
