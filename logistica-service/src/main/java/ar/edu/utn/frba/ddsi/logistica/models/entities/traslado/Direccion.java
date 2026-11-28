package ar.edu.utn.frba.ddsi.logistica.models.entities.traslado;

import dev.morphia.annotations.Embedded;
import lombok.Getter;

// Morphia no puede hidratar records (no permite setear sus campos final por reflexión),
// por eso es una clase con constructor sin argumentos protegido.
@Embedded
@Getter
public class Direccion {
    private final String calle;
    private final int altura;
    private final Integer piso;
    private final String departamento;
    private final String localidad;
    private final String provincia;
    private final String codPostal;
    private final Double latitud;
    private final Double longitud;

    protected Direccion() {
        this.calle = null;
        this.altura = 0;
        this.piso = null;
        this.departamento = null;
        this.localidad = null;
        this.provincia = null;
        this.codPostal = null;
        this.latitud = null;
        this.longitud = null;
    }

    public Direccion(String calle, int altura, Integer piso, String departamento,
                     String localidad, String provincia, String codPostal, Double latitud, Double longitud) {
        this.calle = calle;
        this.altura = altura;
        this.piso = piso;
        this.departamento = departamento;
        this.localidad = localidad;
        this.provincia = provincia;
        this.codPostal = codPostal;
        this.latitud = latitud;
        this.longitud = longitud;
    }
}
