package ar.edu.utn.frba.ddsi.logistica.models.entities.traslado;

import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import lombok.Getter;
import lombok.Setter;
import org.bson.types.ObjectId;

@Entity("camiones")
@Getter
public class Camion {
    @Id
    @Setter
    private ObjectId idCamion;
    @Setter
    private String patente;
    @Setter
    private String marca;
    @Setter
    private String modelo;
    @Setter
    private Double capacidadVolumen;
    @Setter
    private Double altura;
    @Setter
    private Double capacidadDeCarga;
    private Ubicacion ubicacionActual;

    protected Camion() {
    }

    public Camion(String patente, String marca, String modelo, Double capacidadVolumen, Double altura,
                  Double capacidadDeCarga) {
        this.idCamion = null;
        this.patente = patente;
        this.marca = marca;
        this.modelo = modelo;
        this.capacidadVolumen = capacidadVolumen;
        this.altura = altura;
        this.capacidadDeCarga = capacidadDeCarga;
        this.ubicacionActual = null;
    }

    public void actualizarUbicacion(Ubicacion nuevaUbicacion) {
        // Una posición vieja que llega tarde no pisa a la más nueva. Pero si la guardada quedó con
        // una hora futura, no puede trabar el seguimiento: cualquier posición válida la reemplaza.
        if (this.ubicacionActual != null && !this.ubicacionActual.esDelFuturo()
                && !nuevaUbicacion.getTimestamp().isAfter(this.ubicacionActual.getTimestamp())) {
            return;
        }
        this.ubicacionActual = nuevaUbicacion;
    }
}
