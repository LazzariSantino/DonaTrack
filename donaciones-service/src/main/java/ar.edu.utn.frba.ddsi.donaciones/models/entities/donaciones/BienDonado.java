package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "bienDonado", check = {
        @CheckConstraint(constraint = "unidad IN ('KILOGRAMOS','GRAMOS','LITROS','UNIDADES')"),
        @CheckConstraint(constraint = "estadoFisico IS NULL OR estadoFisico IN ('USADO','NUEVO')")
})
@Getter
@Setter
public class BienDonado extends Persistente {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "bien_id", nullable = false)
    private Bien bien;

    // La carga de origen se conserva aunque el bien viaje a una donación segmentada o
    // a una fracción: es la trazabilidad que el DER pide con las dos FKs.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cargaDonacion_id")
    private CargaDonacion cargaDonacion;

    @Column(name = "cantidad", nullable = false)
    private double cantidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidad", length = 20, nullable = false)
    private Unidad unidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "estadoFisico", length = 20)
    private EstadoBien estadoFisico;

    @Column(name = "fechaVencimiento")
    private LocalDate fechaVencimiento;

    @Column(name = "foto", length = 500)
    private String foto;

    protected BienDonado() {
    }

    public BienDonado(Bien bien, double cantidad, Unidad unidad, EstadoBien estadoFisico, LocalDate fechaVencimiento, String foto) {
        this.bien = bien;
        this.cantidad = cantidad;
        this.unidad = unidad;
        this.estadoFisico = estadoFisico;
        this.fechaVencimiento = fechaVencimiento;
        this.foto = foto;
    }

    public String resumen() {
        String numero = this.cantidad == Math.rint(this.cantidad)
                ? String.valueOf((long) this.cantidad)
                : String.valueOf(this.cantidad).replace('.', ',');
        String medida = switch (this.unidad) {
            case UNIDADES -> this.cantidad == 1 ? "unidad" : "unidades";
            case KILOGRAMOS -> "kg";
            case GRAMOS -> "g";
            case LITROS -> this.cantidad == 1 ? "litro" : "litros";
        };
        String estado = this.estadoFisico == null ? "" : " (" + this.estadoFisico.name().toLowerCase() + ")";
        return numero + " " + medida + " de " + this.bien.getDescripcion() + estado;
    }

    public void reducirCantidad(double cantidadARestar) {
        if (cantidadARestar > this.cantidad) {
            throw new IllegalArgumentException("No se puede restar más de lo que hay");
        }
        this.cantidad -= cantidadARestar;
    }

    public BienDonado clonarConCantidad(double nuevaCantidad) {
        BienDonado fraccion = new BienDonado(
                this.bien,
                nuevaCantidad,
                this.unidad,
                this.estadoFisico,
                this.fechaVencimiento,
                this.foto
        );
        fraccion.cargaDonacion = this.cargaDonacion;
        return fraccion;
    }
}
