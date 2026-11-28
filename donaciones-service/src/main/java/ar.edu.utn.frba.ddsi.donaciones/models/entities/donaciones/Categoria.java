package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.converters.CondicionDelBienConverter;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "categoria", check = @CheckConstraint(constraint = "condicion IN ('PERECEDERO','DURABLE')"))
@Getter
@Setter
public class Categoria extends Persistente {
    @Column(name = "nombre", length = 100, nullable = false, unique = true)
    private String nombre;

    @Convert(converter = CondicionDelBienConverter.class)
    @Column(name = "condicion", length = 20, nullable = false)
    private CondicionDelBien condicion;

    protected Categoria() {
    }

    public Categoria(String nombre) {
        this(nombre, new Durable());
    }

    public Categoria(String nombre, CondicionDelBien condicion) {
        this.nombre = nombre;
        this.condicion = condicion;
    }
}
