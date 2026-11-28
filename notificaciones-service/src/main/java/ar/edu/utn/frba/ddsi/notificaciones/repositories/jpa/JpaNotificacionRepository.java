package ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoEstadoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.FiltroNotificaciones;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.NotificacionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JpaNotificacionRepository implements NotificacionRepository {

    private final SpringDataNotificacionRepository springDataRepository;

    public JpaNotificacionRepository(SpringDataNotificacionRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Notificacion> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Notificacion save(Notificacion notificacion) {
        return springDataRepository.save(notificacion);
    }

    @Override
    public void delete(Notificacion notificacion) {
        springDataRepository.delete(notificacion);
    }

    @Override
    public Page<Notificacion> buscar(FiltroNotificaciones filtro, Pageable pagina) {
        return springDataRepository.findAll(especificacion(filtro), pagina);
    }

    @Override
    public Map<String, Long> contarPorMotivo(String tipoPersona, Long personaId) {
        Map<String, Long> cuentas = new LinkedHashMap<>();
        for (Object[] fila : springDataRepository.contarPorMotivo(tipoPersona, personaId)) {
            MotivoNotificacion motivo = fila[0] == null ? MotivoNotificacion.GENERAL : (MotivoNotificacion) fila[0];
            cuentas.merge(motivo.name(), (Long) fila[1], Long::sum);
        }
        return cuentas;
    }

    @Override
    public List<Notificacion> paraReintentar(LocalDateTime hasta, int maximo) {
        return springDataRepository.findByProximoIntentoLessThanEqualOrderByProximoIntento(hasta, Limit.of(maximo));
    }

    @Override
    public boolean yaSeRegistro(Long personaId, String tipoPersona, MotivoNotificacion motivo, String mensaje) {
        return springDataRepository.existsByPersonaIdAndTipoPersonaAndMotivoAndMensaje(personaId, tipoPersona, motivo, mensaje);
    }

    @Override
    public long contarNoLeidas(String tipoPersona, Long personaId) {
        return springDataRepository.contarSinEstado(tipoPersona, personaId, TipoEstadoNotificacion.LEIDA);
    }

    @Override
    public List<Notificacion> findUltimasDePersona(Long personaId, String tipoPersona, int cantidad) {
        return springDataRepository.findByPersonaIdAndTipoPersonaOrderByIdDesc(personaId, tipoPersona, Limit.of(cantidad));
    }

    @Override
    public List<Notificacion> findNoLeidasDePersona(Long personaId, String tipoPersona) {
        return springDataRepository.findSinEstado(personaId, tipoPersona, TipoEstadoNotificacion.LEIDA);
    }

    private static Specification<Notificacion> especificacion(FiltroNotificaciones filtro) {
        return (notificacion, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (filtro.esDeUnaPersona()) {
                condiciones.add(cb.equal(notificacion.get("personaId"), filtro.personaId()));
                condiciones.add(cb.equal(notificacion.get("tipoPersona"), filtro.tipoPersona()));
            }
            if (!filtro.motivos().isEmpty()) {
                Predicate delMotivo = notificacion.get("motivo").in(filtro.motivos());
                condiciones.add(filtro.motivos().contains(MotivoNotificacion.GENERAL)
                        ? cb.or(delMotivo, cb.isNull(notificacion.get("motivo")))
                        : delMotivo);
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
