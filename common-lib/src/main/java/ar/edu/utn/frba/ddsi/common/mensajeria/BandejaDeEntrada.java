package ar.edu.utn.frba.ddsi.common.mensajeria;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class BandejaDeEntrada<T extends MensajeEntrante> {

    private static final int LARGO_DEL_ERROR = 500;

    @PersistenceContext
    private EntityManager entityManager;

    private final Class<T> clase;
    private final Supplier<T> fabrica;

    public BandejaDeEntrada(Class<T> clase, Supplier<T> fabrica) {
        this.clase = clase;
        this.fabrica = fabrica;
    }

    @Transactional
    public boolean registrar(Message mensaje) {
        MessageProperties propiedades = mensaje.getMessageProperties();
        String cola = propiedades.getConsumerQueue();
        String idMensaje = propiedades.getMessageId() != null ? propiedades.getMessageId() : UUID.randomUUID().toString();
        boolean yaEsta = !entityManager.createQuery("select m.id from " + entidad() + " m where m.clave = :clave", Long.class)
                .setParameter("clave", MensajeEntrante.claveDe(cola, idMensaje))
                .setMaxResults(1)
                .getResultList().isEmpty();
        if (yaEsta) {
            return false;
        }
        Object tipo = propiedades.getHeaders().get(MensajeDeEvento.ENCABEZADO_DE_TIPO);
        T entrante = fabrica.get();
        entrante.cargar(idMensaje, cola, tipo == null ? null : tipo.toString(),
                new String(mensaje.getBody(), StandardCharsets.UTF_8), LocalDateTime.now());
        entityManager.persist(entrante);
        return true;
    }

    @Transactional(readOnly = true)
    public List<T> pendientes(int maximo) {
        return entityManager.createQuery("select m from " + entidad()
                        + " m where m.estado = :estado and m.proximoIntento <= :ahora order by m.id", clase)
                .setParameter("estado", EstadoDelMensajeEntrante.PENDIENTE)
                .setParameter("ahora", LocalDateTime.now())
                .setMaxResults(maximo)
                .getResultList();
    }

    @Transactional(readOnly = true)
    public long cantidadEn(EstadoDelMensajeEntrante estado) {
        return entityManager.createQuery("select count(m) from " + entidad() + " m where m.estado = :estado", Long.class)
                .setParameter("estado", estado)
                .getSingleResult();
    }

    @Transactional
    public void marcarProcesado(Long id) {
        entityManager.createQuery("update " + entidad()
                        + " m set m.estado = :estado, m.procesado = :ahora, m.proximoIntento = null where m.id = :id")
                .setParameter("estado", EstadoDelMensajeEntrante.PROCESADO)
                .setParameter("ahora", LocalDateTime.now())
                .setParameter("id", id)
                .executeUpdate();
    }

    @Transactional
    public void registrarFallo(Long id, String error, Duration espera, boolean definitivo) {
        entityManager.createQuery("update " + entidad() + " m set m.intentos = m.intentos + 1, m.ultimoError = :error, "
                        + "m.estado = :estado, m.proximoIntento = :proximo where m.id = :id")
                .setParameter("error", recortar(error))
                .setParameter("estado", definitivo ? EstadoDelMensajeEntrante.FALLIDO : EstadoDelMensajeEntrante.PENDIENTE)
                .setParameter("proximo", definitivo ? null : LocalDateTime.now().plus(espera))
                .setParameter("id", id)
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
