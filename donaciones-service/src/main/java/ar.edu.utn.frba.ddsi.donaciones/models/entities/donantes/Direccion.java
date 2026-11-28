package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;

// Deja de ser record porque Hibernate necesita una clase no final con constructor sin
// argumentos. Los accesores conservan el nombre que tenían como componentes.
@Embeddable
public class Direccion {
    @Column(name = "calle", length = 100)
    private String calle;

    @Column(name = "altura")
    private int altura;

    @Column(name = "piso", length = 10)
    private Integer piso;

    @Column(name = "departamento", length = 10)
    private String departamento;

    @Column(name = "localidad", length = 100)
    private String localidad;

    @Column(name = "provincia", length = 100)
    private String provincia;

    @Column(name = "codigoPostal", length = 10)
    private String codPostal;

    protected Direccion() {
    }

    public Direccion(String calle, int altura, Integer piso, String departamento,
                     String localidad, String provincia, String codPostal) {
        this.calle = calle;
        this.altura = altura;
        this.piso = piso;
        this.departamento = departamento;
        this.localidad = localidad;
        this.provincia = provincia;
        this.codPostal = codPostal;
    }

    public String calle() {
        return this.calle;
    }

    public int altura() {
        return this.altura;
    }

    public Integer piso() {
        return this.piso;
    }

    public String departamento() {
        return this.departamento;
    }

    public String localidad() {
        return this.localidad;
    }

    public String provincia() {
        return this.provincia;
    }

    public String codPostal() {
        return this.codPostal;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Direccion direccion)) {
            return false;
        }
        return this.altura == direccion.altura
                && Objects.equals(this.calle, direccion.calle)
                && Objects.equals(this.piso, direccion.piso)
                && Objects.equals(this.departamento, direccion.departamento)
                && Objects.equals(this.localidad, direccion.localidad)
                && Objects.equals(this.provincia, direccion.provincia)
                && Objects.equals(this.codPostal, direccion.codPostal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.calle, this.altura, this.piso, this.departamento,
                this.localidad, this.provincia, this.codPostal);
    }
}
