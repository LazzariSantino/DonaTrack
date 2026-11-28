package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "notificacion", check = {
        @CheckConstraint(constraint = "medio IN ('EMAIL','SMS','WHATSAPP','PLATAFORMA')"),
        @CheckConstraint(constraint = "tipoPersona IS NULL OR tipoPersona IN ('DONANTE','ENTIDAD','ADMIN')")
})
@Getter
@Setter
public class Notificacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mensaje", columnDefinition = "TEXT", nullable = false)
    private String mensaje;

    @Column(name = "destinatario", length = 255, nullable = false)
    private String destinatario;

    @Column(name = "medio", length = 20, nullable = false)
    private String medio;

    @Column(name = "persona_id")
    private Long personaId;

    @Column(name = "tipoPersona", length = 20)
    private String tipoPersona;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "motivo", length = 30)
    private MotivoNotificacion motivo;

    @Column(name = "intentos")
    private Integer intentos;

    @Column(name = "proximoIntento")
    private LocalDateTime proximoIntento;

    // El orden lo da la columna "orden", no la hora: dos estados consecutivos pueden
    // registrarse en el mismo instante.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "notificacion_id", nullable = false)
    @OrderColumn(name = "orden")
    private List<EstadoNotificacion> historialNotificaciones;

    protected Notificacion() {
    }

    public Notificacion(String mensaje, String destinatario, String medio, Long personaId, String tipoPersona,
                        MotivoNotificacion motivo) {
        this.id = null;
        this.mensaje = mensaje;
        this.destinatario = destinatario;
        this.medio = medio;
        this.personaId = personaId;
        this.tipoPersona = TipoPersona.normalizar(tipoPersona);
        this.motivo = motivo;
        this.historialNotificaciones = new ArrayList<>();
        this.cambiarEstadoActual(TipoEstadoNotificacion.PENDIENTE);
    }

    // Las notificaciones guardadas antes de que existiera el motivo no lo tienen.
    public String asunto() {
        return (this.motivo != null ? this.motivo : MotivoNotificacion.GENERAL).asunto();
    }

    public EstadoNotificacion getEstadoActual() {
        if (this.historialNotificaciones == null || this.historialNotificaciones.isEmpty()) {
            return null;
        }
        return this.historialNotificaciones.getLast();
    }

    public LocalDateTime getFechaDeCreacion() {
        if (this.historialNotificaciones == null || this.historialNotificaciones.isEmpty()) {
            return null;
        }
        return this.historialNotificaciones.getFirst().getHoraDeEstado();
    }

    public boolean estaLeida() {
        return this.historialNotificaciones.stream()
                .anyMatch(estado -> estado.getTipo() == TipoEstadoNotificacion.LEIDA);
    }

    public void marcarComoLeida() {
        if (!this.estaLeida()) {
            this.cambiarEstadoActual(TipoEstadoNotificacion.LEIDA);
        }
    }

    public void cambiarEstadoActual(TipoEstadoNotificacion nuevoTipo) {
        this.historialNotificaciones.add(new EstadoNotificacion(nuevoTipo));
    }

    public void marcarComoCompletada() {
        this.cambiarEstadoActual(TipoEstadoNotificacion.COMPLETADA);
    }

    public void marcarComoFallida(String motivo) {
        this.historialNotificaciones.add(new EstadoNotificacion(TipoEstadoNotificacion.FALLIDA, motivo));
    }

    public void esperarAlCanal(String motivo, LocalDateTime ahora, Duration espera, Duration esperaMaxima) {
        this.marcarComoFallida(motivo);
        this.intentos = this.intentosHechos() + 1;
        Duration siguiente = espera.multipliedBy(1L << Math.min(this.intentos - 1, 20));
        this.proximoIntento = ahora.plus(siguiente.compareTo(esperaMaxima) > 0 ? esperaMaxima : siguiente);
    }

    public void esperarSinIntentar(LocalDateTime cuando) {
        this.proximoIntento = cuando;
    }

    public void rechazarDestinatario(String motivo) {
        this.marcarComoFallida(motivo);
        this.intentos = this.intentosHechos() + 1;
        this.proximoIntento = null;
    }

    public boolean vencio(LocalDateTime ahora, Duration vigencia) {
        LocalDateTime creada = this.getFechaDeCreacion();
        return creada != null && creada.plus(vigencia).isBefore(ahora);
    }

    public void vencer() {
        this.marcarComoFallida("Venció sin poder enviarse: el canal estuvo sin funcionar todo ese tiempo");
        this.proximoIntento = null;
    }

    public void registrarEnvio() {
        this.intentos = this.intentosHechos() + 1;
        this.proximoIntento = null;
        this.marcarComoCompletada();
    }

    public int intentosHechos() {
        return this.intentos == null ? 0 : this.intentos;
    }
}
