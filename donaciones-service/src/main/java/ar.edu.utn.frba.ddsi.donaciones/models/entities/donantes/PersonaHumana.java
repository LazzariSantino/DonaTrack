package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "personaHumana", check = {
        @CheckConstraint(constraint = "genero IN ('FEMENINO','MASCULINO','OTRO')"),
        @CheckConstraint(constraint = "tipoDocumento IN ('DNI','PASAPORTE','CUIL','CUIT')")
})
@PrimaryKeyJoinColumn(name = "donante_id")
@DiscriminatorValue("PERSONA_HUMANA")
@Getter
@Setter
public class PersonaHumana extends Donante {
    @Column(name = "nombre", length = 100)
    private String nombre;

    @Column(name = "apellido", length = 100)
    private String apellido;

    @Column(name = "fechaNacimiento")
    private LocalDate fechaDeNacimiento;

    @Embedded
    private Documento documento;

    @Enumerated(EnumType.STRING)
    @Column(name = "genero", length = 20)
    private Genero genero;

    @Embedded
    private Direccion direccion;

    protected PersonaHumana() {
    }

    public PersonaHumana(String nombre, String apellido, LocalDate fechaDeNacimiento, Documento documento,
                         Genero genero, Direccion direccion, MedioDeContacto correoObligatorio) {
        super(correoObligatorio);
        this.nombre = nombre;
        this.apellido = apellido;
        this.fechaDeNacimiento = fechaDeNacimiento;
        this.documento = documento;
        this.genero = genero;
        this.direccion = direccion;
    }

    @Override
    public String nombreParaMostrar() {
        return this.apellido == null || this.apellido.isBlank() ? this.nombre : this.nombre + " " + this.apellido;
    }

    public void cambiarDocumento(TipoDocumento tipo, String numero) {
        if (this.documento == null || !this.documento.esElMismo(tipo, numero)) {
            this.documento = new Documento(tipo, numero);
        }
    }

    @Override
    public Documento documentoIdentificatorio() {
        return this.documento;
    }
}
