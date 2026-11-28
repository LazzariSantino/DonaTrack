package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "rubro")
@Getter
public class Rubro extends Persistente {
    @Column(name = "nombre", length = 80, nullable = false, unique = true)
    private String nombre;

    protected Rubro() {
    }

    public Rubro(String nombre) {
        this.nombre = nombre;
    }
}
