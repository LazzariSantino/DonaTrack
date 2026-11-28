package ar.edu.utn.frba.ddsi.donaciones.models.entities.contactos;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoFactory;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;

// El DER le da tabla propia al contacto del donante, pero lo aplana en columnas para
// representante y entidad beneficiaria: esos contactos no se consultan por separado.
@Embeddable
public class ContactoEmbebido implements MedioDeContacto {
    @Column(name = "medioContacto_tipo", length = 20)
    private String tipo;

    @Column(name = "medioContacto_valor", length = 255)
    private String valor;

    protected ContactoEmbebido() {
    }

    public ContactoEmbebido(String tipo, String valor) {
        ContactoFactory.crearContacto(tipo, valor);
        this.tipo = tipo.toUpperCase().trim();
        this.valor = valor.trim();
    }

    public static ContactoEmbebido desde(MedioDeContacto medio) {
        if (medio == null) {
            return null;
        }
        if (medio instanceof ContactoEmbebido embebido) {
            return embebido;
        }
        return new ContactoEmbebido(medio.getTipo(), medio.getValor());
    }

    @Override
    public String getValor() {
        return this.valor;
    }

    @Override
    public String getTipo() {
        return this.tipo;
    }

    // Se delega en la implementación real del medio: la regla de validez es suya, no de la columna.
    @Override
    public boolean esDestinoValido(String destino) {
        try {
            ContactoFactory.crearContacto(this.tipo, destino);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof ContactoEmbebido contacto)) {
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
