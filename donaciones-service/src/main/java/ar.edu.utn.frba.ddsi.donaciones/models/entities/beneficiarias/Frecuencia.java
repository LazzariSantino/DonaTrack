package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Catálogo compartido: el nombre es UNIQUE, así que las necesidades recurrentes
// reutilizan la fila en lugar de crear una frecuencia por alta.
@Entity
@Table(name = "frecuencia", check = @CheckConstraint(constraint = "cantidadDeDias > 0"))
public class Frecuencia extends Persistente {
    @Column(name = "nombre", length = 40, nullable = false, unique = true)
    private String nombre;

    @Column(name = "cantidadDeDias", nullable = false)
    private int cantidadDias;

    protected Frecuencia() {
    }

    public Frecuencia(String nombre, int cantidadDias) {
        this.nombre = nombre;
        this.cantidadDias = cantidadDias;
    }

    public String nombre() {
        return this.nombre;
    }

    public int cantidadDias() {
        return this.cantidadDias;
    }
}
