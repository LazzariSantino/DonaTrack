package ar.edu.utn.frba.ddsi.logistica.models.entities.traslado;

import dev.morphia.annotations.Embedded;
import lombok.Getter;
import org.bson.types.ObjectId;

import java.util.Objects;

// Referencia por id: Morphia embebe (copia) las entidades anidadas en vez de referenciarlas.
@Embedded
@Getter
public class Destino {
    private final Direccion direccion;
    private final ObjectId entregaId;

    protected Destino() {
        this.direccion = null;
        this.entregaId = null;
    }

    public Destino(Direccion direccion, ObjectId entregaId) {
        this.direccion = direccion;
        this.entregaId = entregaId;
    }

    public boolean esDe(ObjectId entregaId) {
        return this.entregaId != null && this.entregaId.equals(entregaId);
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) return true;
        if (!(otro instanceof Destino destino)) return false;
        return Objects.equals(this.entregaId, destino.entregaId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.entregaId);
    }
}
