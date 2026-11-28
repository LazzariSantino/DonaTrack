package ar.edu.utn.frba.ddsi.notificaciones.repositories;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface NotificacionRepository {
    Optional<Notificacion> findById(Long id);
    Notificacion save(Notificacion notificacion);
    void delete(Notificacion notificacion);

    Page<Notificacion> buscar(FiltroNotificaciones filtro, Pageable pagina);

    // tipoPersona y personaId en null: en todas las bandejas.
    Map<String, Long> contarPorMotivo(String tipoPersona, Long personaId);
    long contarNoLeidas(String tipoPersona, Long personaId);

    List<Notificacion> paraReintentar(LocalDateTime hasta, int maximo);

    boolean yaSeRegistro(Long personaId, String tipoPersona, MotivoNotificacion motivo, String mensaje);

    List<Notificacion> findUltimasDePersona(Long personaId, String tipoPersona, int cantidad);
    List<Notificacion> findNoLeidasDePersona(Long personaId, String tipoPersona);
}
