package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.contactos.ContactoEmbebido;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "representante",
        check = @CheckConstraint(constraint = "medioContacto_tipo IN ('WHATSAPP','SMS','EMAIL')"))
@Getter
@Setter
public class Representante extends Persistente {
    @Column(name = "nombre", length = 100)
    private String nombre;

    @Column(name = "apellido", length = 100)
    private String apellido;

    @Embedded
    private ContactoEmbebido medioDeContacto;

    protected Representante() {
    }

    public Representante(String nombre, String apellido, MedioDeContacto medioDeContacto) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.medioDeContacto = ContactoEmbebido.desde(medioDeContacto);
    }

    public void setMedioDeContacto(MedioDeContacto medioDeContacto) {
        this.medioDeContacto = ContactoEmbebido.desde(medioDeContacto);
    }
}
