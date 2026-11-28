package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "insignia")
@Getter
public class Insignia extends Persistente {
    @Column(name = "nombre", length = 255, nullable = false)
    private String nombre;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @Column(name = "imagen", length = 255)
    private String imagen;

    protected Insignia() {
    }

    public Insignia(String nombre, String descripcion, String imagen) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.imagen = imagen;
    }

    public void editar(String nuevoNombre, String nuevaDescripcion, String nuevaImagen) {
        this.nombre = nuevoNombre;
        this.descripcion = nuevaDescripcion;
        if (nuevaImagen != null) {
            this.imagen = nuevaImagen;
        }
    }

    public boolean tieneImagen() {
        return this.imagen != null && !this.imagen.isBlank();
    }
}
