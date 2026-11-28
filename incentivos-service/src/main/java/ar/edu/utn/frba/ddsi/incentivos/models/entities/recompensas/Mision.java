package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.converters.EstrategiaMisionConverter;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaMision;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "mision", check = {
        @CheckConstraint(constraint = "estrategiaMision IN "
                + "('RACHA','COMPLETITUD','HABIL_DONADOR','DONACION_EXITOSA')"),
        @CheckConstraint(constraint = "objetivo > 0")
})
@Getter
@Setter
public class Mision extends Persistente {
    @Column(name = "nombre", length = 255, nullable = false)
    private String nombre;

    @Column(name = "descripcion", length = 255, nullable = false)
    private String descripcion;

    @Column(name = "objetivo", nullable = false)
    private int objetivo;

    @Convert(converter = EstrategiaMisionConverter.class)
    @Column(name = "estrategiaMision", length = 30, nullable = false)
    private EstrategiaMision estrategia;

    // Las misiones se retiran, no se borran: hay progresos e historial apuntándolas.
    @Column(name = "activa", nullable = false)
    private boolean activa = true;

    @ManyToOne(fetch = FetchType.EAGER, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "insignia_id", unique = true)
    private Insignia insignia;

    protected Mision() {
    }

    public Mision(String nombre, String descripcion, int objetivo, EstrategiaMision estrategia) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.objetivo = objetivo;
        this.estrategia = estrategia;
        this.activa = true;
    }
}
