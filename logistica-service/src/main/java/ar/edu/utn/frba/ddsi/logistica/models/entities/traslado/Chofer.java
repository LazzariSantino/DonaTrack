package ar.edu.utn.frba.ddsi.logistica.models.entities.traslado;

import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import dev.morphia.annotations.IndexOptions;
import dev.morphia.annotations.Indexed;
import lombok.Getter;
import lombok.Setter;
import org.bson.types.ObjectId;

@Entity("choferes")
@Getter
public class Chofer {
    @Id
    private ObjectId id;

    @Indexed(options = @IndexOptions(unique = true))
    private Long legajo;

    @Setter
    private String nombre;

    @Setter
    private String apellido;

    @Setter
    private ObjectId camionAsignado;

    protected Chofer() {
    }

    public Chofer(Long legajo, String nombre, String apellido) {
        this.legajo = legajo;
        this.nombre = nombre;
        this.apellido = apellido;
    }

    public String nombreCompleto() {
        return this.nombre + " " + this.apellido;
    }

    public boolean tieneCamion() {
        return this.camionAsignado != null;
    }
}
