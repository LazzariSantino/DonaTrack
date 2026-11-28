package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;

public interface SpringDataNecesidadRepository extends JpaRepository<Necesidad, Long>,
        JpaSpecificationExecutor<Necesidad> {
    List<Necesidad> findBySubcategoriaIdAndFechaBajaIsNull(Long subcategoriaId);

    @Query("""
           SELECT n FROM Necesidad n
             JOIN n.asignaciones a
            WHERE a.donacion.id = :donacionId
           """)
    Optional<Necesidad> findByDonacionAsignada(@Param("donacionId") Long donacionId);

    @Query("""
           SELECT a.donacion.id, n.entidadNecesitada FROM Necesidad n
             JOIN n.asignaciones a
            WHERE a.donacion.id IN :donacionIds
           """)
    List<Object[]> findEntidadesDeLasDonaciones(@Param("donacionIds") Collection<Long> donacionIds);
}
