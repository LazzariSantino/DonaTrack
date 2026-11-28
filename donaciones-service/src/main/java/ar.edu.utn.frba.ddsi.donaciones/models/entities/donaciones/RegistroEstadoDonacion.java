package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

// Deja de ser record porque Hibernate necesita constructor sin argumentos. Los
// accesores conservan el nombre que tenían como componentes.
@Entity
@Table(name = "estadoDonacion", check = @CheckConstraint(constraint = "estado IN "
        + "('EN_DEPOSITO','ASIGNACION_REALIZADA','LISTA_PARA_ENTREGAR','EN_TRASLADO',"
        + "'ENTREGADA','ENTREGA_FALLIDA','VENCIDA')"))
public class RegistroEstadoDonacion extends Persistente {
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 30, nullable = false)
    private EstadoDonacion estado;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "motivo", length = 255)
    private String motivo;

    @Column(name = "responsable", length = 120)
    private String responsable;

    @Column(name = "rolDelResponsable", length = 20)
    private String rolDelResponsable;

    protected RegistroEstadoDonacion() {
    }

    public RegistroEstadoDonacion(EstadoDonacion estado, LocalDateTime fecha, String motivo) {
        this.estado = estado;
        this.fecha = fecha;
        this.motivo = motivo;
        ResponsableDelCambio quien = ResponsableDelCambio.actual();
        this.responsable = quien.usuario();
        this.rolDelResponsable = quien.rol();
    }

    public EstadoDonacion estado() {
        return this.estado;
    }

    public LocalDateTime fecha() {
        return this.fecha;
    }

    public String motivo() {
        return this.motivo;
    }

    public String responsable() {
        return this.responsable;
    }

    public String rolDelResponsable() {
        return this.rolDelResponsable;
    }
}
