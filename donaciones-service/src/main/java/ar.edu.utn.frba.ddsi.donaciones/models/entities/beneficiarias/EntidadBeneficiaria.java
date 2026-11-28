package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.contactos.ContactoEmbebido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "entidadBeneficiaria", check = {
        @CheckConstraint(constraint = "tipoEntidad IN "
                + "('COMEDOR_COMUNITARIO','HOSPITAL_PUBLICO','ESCUELA','MERENDERO','ONG_ASOCIADA')"),
        @CheckConstraint(constraint = "medioContacto_tipo IN ('WHATSAPP','SMS','EMAIL')")
})
@Getter
@Setter
public class EntidadBeneficiaria extends Persistente {
    @Enumerated(EnumType.STRING)
    @Column(name = "tipoEntidad", length = 30)
    private TipoEntidad tipo;

    @Column(name = "razonSocial", length = 100)
    private String razonSocial;

    @Embedded
    private Direccion direccion;

    @Embedded
    private ContactoEmbebido medioDeContacto;

    // Opcionales; si faltan, logística aproxima la parada al depósito. El DER no las
    // incluye, pero la planificación de rutas las consume.
    @Column(name = "latitud")
    private Double latitud;

    @Column(name = "longitud")
    private Double longitud;

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    @ElementCollection(fetch = FetchType.EAGER)
    // Un correo no se repite dentro de una entidad, pero la misma persona puede representar a
    // varias (antes era único en todo el sistema: la segunda entidad no se podía guardar y el
    // error revelaba que ese correo ya estaba registrado).
    @CollectionTable(name = "correoRepresentante", joinColumns = @JoinColumn(name = "entidad_id"),
            uniqueConstraints = @UniqueConstraint(name = "uk_correo_por_entidad", columnNames = {"entidad_id", "email"}))
    @Column(name = "email", length = 255)
    private List<String> correosPersonasRepresentantes = new ArrayList<>();

    // El DER no vincula la entidad con la donación de forma directa: el camino es
    // donacion -> asignacion -> necesidad -> entidad, y se recorre desde acá.
    @OneToMany(mappedBy = "entidadNecesitada", fetch = FetchType.LAZY)
    private List<Necesidad> necesidades = new ArrayList<>();

    protected EntidadBeneficiaria() {
    }

    public EntidadBeneficiaria(Long id, TipoEntidad tipo, String razonSocial, Direccion direccion, MedioDeContacto medioDeContacto) {
        this.setId(id);
        this.tipo = tipo;
        this.razonSocial = razonSocial;
        this.direccion = direccion;
        this.medioDeContacto = ContactoEmbebido.desde(medioDeContacto);
    }

    public void setMedioDeContacto(MedioDeContacto medioDeContacto) {
        this.medioDeContacto = ContactoEmbebido.desde(medioDeContacto);
    }

    // Se recibe el ContactoEmail para que valide el formato; a la base va solo la dirección.
    // Si el correo ya está, no se agrega de nuevo.
    public void agregarCorreoPersonaRepresentante(ContactoEmail correo) {
        boolean yaEsta = this.correosPersonasRepresentantes.stream().anyMatch(correo.getValor()::equalsIgnoreCase);
        if (!yaEsta) {
            this.correosPersonasRepresentantes.add(correo.getValor());
        }
    }

    public void darDeBaja(LocalDateTime cuando) {
        if (this.estaDadaDeBaja()) {
            throw new ConflictException("La entidad ya estaba dada de baja");
        }
        if (this.necesidades.stream().anyMatch(Necesidad::tieneDonacionesEnCamino)) {
            throw new ConflictException("La entidad tiene donaciones asignadas que todavía no se entregaron: "
                    + "se puede dar de baja cuando lleguen o se devuelvan al depósito");
        }
        this.necesidades.stream()
                .filter(necesidad -> !necesidad.estaDadaDeBaja())
                .forEach(necesidad -> necesidad.darDeBaja(cuando));
        this.fechaBaja = cuando;
    }

    public boolean estaDadaDeBaja() {
        return this.fechaBaja != null;
    }

    // Derivada del camino del DER, en lugar de una lista propia de donaciones recibidas.
    public List<Donacion> getDonacionesRecibidas() {
        return this.necesidades.stream()
                .flatMap(necesidad -> necesidad.getAsignaciones().stream())
                .map(Asignacion::getDonacion)
                .filter(donacion -> donacion.estaEn(EstadoDonacion.ENTREGADA))
                .toList();
    }

    public boolean tieneCoordenadas() {
        return this.latitud != null && this.longitud != null;
    }

    public void ubicarEn(Double latitud, Double longitud) {
        if ((latitud == null) != (longitud == null)) {
            throw new IllegalArgumentException("Latitud y longitud deben informarse juntas");
        }
        if (latitud != null && (latitud < -90 || latitud > 90 || longitud < -180 || longitud > 180)) {
            throw new IllegalArgumentException("Coordenadas fuera de rango (lat -90..90, long -180..180)");
        }
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public int getCantidadDonacionesUltimoTrimestre() {
        LocalDateTime aPartirDe = LocalDateTime.now().minusMonths(3);

        return (int) this.getDonacionesRecibidas().stream()
                .filter(donacion -> donacion.getHistorialEstados().stream()
                        .anyMatch(registro -> registro.estado() == EstadoDonacion.ENTREGADA
                                && registro.fecha().isAfter(aPartirDe)))
                .count();
    }
}
