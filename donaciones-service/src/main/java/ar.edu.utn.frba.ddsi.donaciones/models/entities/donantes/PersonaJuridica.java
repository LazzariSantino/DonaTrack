package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "personaJuridica",
        check = @CheckConstraint(constraint = "tipoOrganizacion IN ('GUBERNAMENTAL','ONG','EMPRESA','INSTITUCION')"),
        uniqueConstraints = @UniqueConstraint(name = "uk_cuit", columnNames = "cuit"))
@PrimaryKeyJoinColumn(name = "donante_id")
@DiscriminatorValue("PERSONA_JURIDICA")
@Getter
@Setter
public class PersonaJuridica extends Donante {
    @Column(name = "razonSocial", length = 100)
    private String razonSocial;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipoOrganizacion", length = 30)
    private TipoOrganizacion tipo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "rubro_id")
    private Rubro rubro;

    // El DER lo guarda plano, sin tipoDocumento: un CUIT siempre es de tipo CUIT.
    @Column(name = "cuit", length = 100)
    private String cuit;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "personaJuridica_id")
    private List<Representante> representantes = new ArrayList<>();

    protected PersonaJuridica() {
    }

    public PersonaJuridica(String razonSocial, TipoOrganizacion tipo, Rubro rubro, String cuit,
                           MedioDeContacto correoObligatorio) {
        super(correoObligatorio);
        this.razonSocial = razonSocial;
        this.tipo = tipo;
        this.rubro = rubro;
        this.cuit = new Documento(TipoDocumento.CUIT, cuit).numero();
    }

    public void setCuit(String cuit) {
        Documento actual = this.documentoIdentificatorio();
        if (actual == null || !actual.esElMismo(TipoDocumento.CUIT, cuit)) {
            this.cuit = new Documento(TipoDocumento.CUIT, cuit).numero();
        }
    }

    public String cuitFormateado() {
        return this.cuit == null ? null : TipoDocumento.CUIT.formatear(this.cuit);
    }

    public void agregarRepresentantes(Representante... representantesNuevos) {
        Collections.addAll(this.representantes, representantesNuevos);
    }

    @Override
    public String nombreParaMostrar() {
        return this.razonSocial;
    }

    @Override
    public Documento documentoIdentificatorio() {
        return this.cuit == null ? null : Documento.yaGuardado(TipoDocumento.CUIT, this.cuit);
    }
}
