package ar.edu.utn.frba.ddsi.common.mensajeria;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

public class BandejaDeSalida<T extends MensajeSaliente> implements FuenteDeMensajesSalientes {

    private static final int LARGO_DEL_ERROR = 500;

    @PersistenceContext
    private EntityManager entityManager;

    private final Class<T> clase;
    private final Supplier<T> fabrica;
    private final MessageConverter conversor;
    private final Duration retencion;

    public BandejaDeSalida(Class<T> clase, Supplier<T> fabrica, MessageConverter conversor, Duration retencion) {
        this.clase = clase;
        this.fabrica = fabrica;
        this.conversor = conversor;
        this.retencion = retencion;
    }

    @Transactional
    public void guardar(String routingKey, Object evento) {
        T mensaje = fabrica.get();
        mensaje.cargar(MensajeDeEvento.de(routingKey, evento, conversor), LocalDateTime.now());
        entityManager.persist(mensaje);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MensajeDeEvento> pendientes(int maximo) {
        return entityManager.createQuery("select m from " + entidad() + " m where m.publicado is null order by m.id", clase)
                .setMaxResults(maximo)
                .getResultList().stream()
                .map(MensajeSaliente::comoMensajeDeEvento)
                .toList();
    }

    @Transactional(readOnly = true)
    public long cantidadPendiente() {
        return entityManager.createQuery("select count(m) from " + entidad() + " m where m.publicado is null", Long.class)
                .getSingleResult();
    }

    @Override
    @Transactional
    public void marcarPublicados(List<MensajeDeEvento> mensajes) {
        if (mensajes.isEmpty()) {
            return;
        }
        entityManager.createQuery("update " + entidad() + " m set m.publicado = :ahora where m.idMensaje in :ids")
                .setParameter("ahora", LocalDateTime.now())
                .setParameter("ids", mensajes.stream().map(MensajeDeEvento::id).toList())
                .executeUpdate();
    }

    @Override
    @Transactional
    public void registrarFallo(MensajeDeEvento mensaje, String error) {
        entityManager.createQuery("update " + entidad()
                        + " m set m.intentos = m.intentos + 1, m.ultimoError = :error where m.idMensaje = :id")
                .setParameter("error", recortar(error))
                .setParameter("id", mensaje.id())
                .executeUpdate();
    }

    @Scheduled(cron = "${donatrack.mensajeria.limpieza-cron:0 30 3 * * *}")
    @Transactional
    public void borrarPublicadosViejos() {
        entityManager.createQuery("delete from " + entidad() + " m where m.publicado < :limite")
                .setParameter("limite", LocalDateTime.now().minus(retencion))
                .executeUpdate();
    }

    private String entidad() {
        return entityManager.getMetamodel().entity(clase).getName();
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= LARGO_DEL_ERROR ? texto : texto.substring(0, LARGO_DEL_ERROR);
    }
}
