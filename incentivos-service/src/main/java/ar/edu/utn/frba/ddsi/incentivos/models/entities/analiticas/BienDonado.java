package ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "bienDonado", check = {
        @CheckConstraint(constraint = "unidad IN ('KILOGRAMOS','GRAMOS','LITROS','UNIDADES')"),
        @CheckConstraint(constraint = "cantidad > 0")
})
@Getter
@Setter
public class BienDonado extends Persistente {
    @Column(name = "categoria_id")
    private Long categoriaId;

    @Column(name = "subcategoria_id")
    private Long subcategoriaId;

    @Column(name = "cantidad", nullable = false)
    private double cantidad;

    // STRING y no ORDINAL: agregar un valor intermedio cambiaría el significado de las filas viejas.
    @Enumerated(EnumType.STRING)
    @Column(name = "unidad", length = 20, nullable = false)
    private Unidad unidad;

    protected BienDonado() {
    }

    public BienDonado(double cantidad, Unidad unidad, Long categoriaId, Long subcategoriaId) {
        this.cantidad = cantidad;
        this.unidad = unidad;
        this.categoriaId = categoriaId;
        this.subcategoriaId = subcategoriaId;
    }
}
