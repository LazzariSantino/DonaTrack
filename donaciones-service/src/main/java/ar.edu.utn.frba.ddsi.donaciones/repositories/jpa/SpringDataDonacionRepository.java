package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SpringDataDonacionRepository extends JpaRepository<Donacion, Long>, JpaSpecificationExecutor<Donacion> {

    // La donación no tiene columna de estado: se resuelve por el último registro del
    // historial. Se compara por id y no por fecha porque dos transiciones pueden caer en
    // el mismo instante, y el id conserva el orden de inserción.
    @Query("""
           SELECT d FROM Donacion d JOIN d.historialEstados e
            WHERE e.estado = :estado
              AND e.id = (SELECT MAX(e2.id) FROM Donacion d2 JOIN d2.historialEstados e2
                           WHERE d2.id = d.id)
           """)
    List<Donacion> findByEstadoActual(@Param("estado") EstadoDonacion estado);
}
