package ar.edu.utn.frba.ddsi.donaciones.models.entities.contactos;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoFactory;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.util.Objects;

// Los ContactoEmail/SMS/WhatsApp viven en common-lib, que no tiene JPA: esta entidad
// guarda tipo y valor, y sigue respondiendo la interfaz para no tocar a quien la consume.
@Entity
@Table(name = "medioDeContacto", check = @CheckConstraint(constraint = "tipo IN ('WHATSAPP','SMS','EMAIL')"),
        indexes = @Index(name = "idx_medio_valor", columnList = "valor"))
public class MedioContacto extends Persistente implements MedioDeContacto {
    @Column(name = "tipo", length = 20, nullable = false)
    private String tipo;

    @Column(name = "valor", length = 255, nullable = false)
    private String valor;

    protected MedioContacto() {
    }

    public MedioContacto(String tipo, String valor) {
        ContactoFactory.crearContacto(tipo, valor);
        this.tipo = tipo.toUpperCase().trim();
        this.valor = valor.trim();
    }

    public static MedioContacto desde(MedioDeContacto medio) {
        if (medio == null) {
            return null;
        }
        if (medio instanceof MedioContacto persistible) {
            return persistible;
        }
        return new MedioContacto(medio.getTipo(), medio.getValor());
    }

    @Override
    public String getValor() {
        return this.valor;
    }

    @Override
    public String getTipo() {
        return this.tipo;
    }

    @Override
    public boolean esDestinoValido(String destino) {
        try {
            ContactoFactory.crearContacto(this.tipo, destino);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // Por tipo y valor, no por id: dos medios recién creados todavía no lo tienen, y
    // Donante los compara para no duplicarlos ni elegir uno que no esté en la lista.
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof MedioContacto contacto)) {
            return false;
        }
        return Objects.equals(this.tipo, contacto.tipo)
                && this.valor.equalsIgnoreCase(contacto.valor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.tipo, this.valor.toLowerCase());
    }
}
