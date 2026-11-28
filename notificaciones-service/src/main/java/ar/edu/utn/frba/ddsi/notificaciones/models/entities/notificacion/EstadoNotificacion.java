package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "estadoNotificacion")
@Getter
public class EstadoNotificacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 20, nullable = false)
    private TipoEstadoNotificacion tipo;

    @Column(name = "horaEstado", nullable = false)
    private LocalDateTime horaDeEstado;

    @Column(name = "detalle", length = 255)
    private String detalle;

    protected EstadoNotificacion() {
    }

    public EstadoNotificacion(TipoEstadoNotificacion tipo) {
        this(tipo, null);
    }

    public EstadoNotificacion(TipoEstadoNotificacion tipo, String detalle) {
        this.id = null;
        this.tipo = tipo;
        this.horaDeEstado = LocalDateTime.now();
        this.detalle = detalle == null || detalle.length() <= 255 ? detalle : detalle.substring(0, 254) + "…";
    }
}
