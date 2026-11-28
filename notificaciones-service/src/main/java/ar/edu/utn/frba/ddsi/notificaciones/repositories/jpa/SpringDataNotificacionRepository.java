package ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoEstadoNotificacion;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SpringDataNotificacionRepository extends JpaRepository<Notificacion, Long>,
        JpaSpecificationExecutor<Notificacion> {

    List<Notificacion> findByPersonaIdAndTipoPersonaOrderByIdDesc(Long personaId, String tipoPersona, Limit limit);

    List<Notificacion> findByProximoIntentoLessThanEqualOrderByProximoIntento(LocalDateTime hasta, Limit limite);

    boolean existsByPersonaIdAndTipoPersonaAndMotivoAndMensaje(Long personaId, String tipoPersona,
                                                              MotivoNotificacion motivo, String mensaje);

    // personaId en null: cuenta en todas las bandejas.
    @Query("""
           SELECT n.motivo, COUNT(n) FROM Notificacion n
            WHERE (:personaId IS NULL OR (n.personaId = :personaId AND n.tipoPersona = :tipoPersona))
            GROUP BY n.motivo
           """)
    List<Object[]> contarPorMotivo(@Param("tipoPersona") String tipoPersona,
                                   @Param("personaId") Long personaId);

    @Query("""
           SELECT COUNT(n) FROM Notificacion n
            WHERE (:personaId IS NULL OR (n.personaId = :personaId AND n.tipoPersona = :tipoPersona))
              AND NOT EXISTS (SELECT 1 FROM n.historialNotificaciones e WHERE e.tipo = :leida)
           """)
    long contarSinEstado(@Param("tipoPersona") String tipoPersona,
                         @Param("personaId") Long personaId,
                         @Param("leida") TipoEstadoNotificacion leida);

    @Query("""
           SELECT n FROM Notificacion n
            WHERE n.personaId = :personaId
              AND n.tipoPersona = :tipoPersona
              AND NOT EXISTS (SELECT 1 FROM n.historialNotificaciones e WHERE e.tipo = :leida)
           """)
    List<Notificacion> findSinEstado(@Param("personaId") Long personaId,
                                     @Param("tipoPersona") String tipoPersona,
                                     @Param("leida") TipoEstadoNotificacion leida);
}
