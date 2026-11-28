package ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Direccion;
import dev.morphia.annotations.Embedded;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

// Una parada del recorrido: todo lo que va a una misma entidad beneficiaria. Es lo que el
// proveedor llama "delivery", y lo que se le vuelve a mandar si no la pudo asignar.
@Embedded
@Getter
public class DetalleEntregaPlanificada {
    private final Long entidadBeneficiariaId;
    private final List<Long> donacionIds;
    private final Direccion direccion;
    private final double pesoKg;
    private final double volumenM3;

    protected DetalleEntregaPlanificada() {
        this.entidadBeneficiariaId = null;
        this.donacionIds = new ArrayList<>();
        this.direccion = null;
        this.pesoKg = 0;
        this.volumenM3 = 0;
    }

    public DetalleEntregaPlanificada(Long entidadBeneficiariaId, List<Long> donacionIds, Direccion direccion) {
        this(entidadBeneficiariaId, donacionIds, direccion, 0, 0);
    }

    public DetalleEntregaPlanificada(Long entidadBeneficiariaId, List<Long> donacionIds, Direccion direccion,
                                     double pesoKg, double volumenM3) {
        this.entidadBeneficiariaId = entidadBeneficiariaId;
        this.donacionIds = new ArrayList<>(donacionIds);
        this.direccion = direccion;
        this.pesoKg = pesoKg;
        this.volumenM3 = volumenM3;
    }

    public String codigoDeEntrega() {
        return "ENT-" + this.entidadBeneficiariaId;
    }

    public int cantidadDeDonaciones() {
        return this.donacionIds.size();
    }
}
