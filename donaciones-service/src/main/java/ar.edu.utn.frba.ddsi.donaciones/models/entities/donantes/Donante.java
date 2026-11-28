package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.contactos.MedioContacto;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CargaDonacion;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

// El tipo de donante pasó de composición a herencia: el DER lo modela con tablas
// personaHumana y personaJuridica que comparten la PK de donante (JOINED).
@Entity
@Table(name = "donante",
        check = @CheckConstraint(constraint = "tipoDonante IN ('PERSONA_HUMANA','PERSONA_JURIDICA')"))
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "tipoDonante", length = 30)
@Getter
@Setter
public abstract class Donante extends Persistente {
    // Un único lugar para el plazo: lo usan el propio donante, el repositorio que arma la
    // consulta de inactivos y el evento que se publica.
    public static final int DIAS_PARA_INACTIVIDAD = 20;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "donante_id")
    private List<MedioContacto> contactosDisponibles = new ArrayList<>();

    @ManyToOne(cascade = CascadeType.PERSIST, fetch = FetchType.EAGER)
    @JoinColumn(name = "medioPredeterminado_id")
    private MedioContacto medioPredeterminado;

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<CargaDonacion> donaciones = new ArrayList<>();

    // El DER no la incluye, pero la sincronización con incentivos pide las altas
    // posteriores a una fecha, así que se conserva como columna.
    @Column(name = "fechaDeAlta", nullable = false)
    private LocalDateTime fechaDeAlta;

    @Column(name = "fechaUltimaActividad")
    private LocalDateTime fechaUltimaActividad;

    @Column(name = "ultimaInvitacion")
    private LocalDateTime ultimaInvitacion;

    // Cuándo se le avisó por última vez que estaba inactivo. Se avisa una sola vez por cada
    // período sin actividad: vuelve a corresponder sólo si después dona y otra vez pasan 20 días.
    @Column(name = "ultimoAvisoDeInactividad")
    private LocalDateTime ultimoAvisoDeInactividad;

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    protected Donante() {
    }

    protected Donante(MedioDeContacto correoObligatorio) {
        MedioContacto correo = MedioContacto.desde(correoObligatorio);
        this.contactosDisponibles.add(correo);
        this.medioPredeterminado = correo;
        this.fechaDeAlta = LocalDateTime.now();
        this.fechaUltimaActividad = null;
    }

    public abstract String nombreParaMostrar();

    public void darDeBaja(LocalDateTime cuando) {
        if (this.estaDadoDeBaja()) {
            throw new ConflictException("La persona donante ya estaba dada de baja");
        }
        this.fechaBaja = cuando;
    }

    public boolean estaDadoDeBaja() {
        return this.fechaBaja != null;
    }

    public boolean puedeRecibirInvitacion(LocalDateTime ahora) {
        return this.ultimaInvitacion == null || !this.ultimaInvitacion.plus(JwtTokens.DURACION_INVITACION).isAfter(ahora);
    }

    public void registrarInvitacion(LocalDateTime cuando) {
        this.ultimaInvitacion = cuando;
    }

    public Optional<String> correo() {
        return this.contactosDisponibles.stream()
                .filter(medio -> "EMAIL".equals(medio.getTipo()))
                .map(MedioContacto::getValor)
                .findFirst();
    }

    public abstract Documento documentoIdentificatorio();

    // Agregar un medio no lo vuelve el predeterminado: son dos decisiones distintas.
    public void agregarMedioDeContacto(MedioDeContacto nuevoMedio) {
        MedioContacto medio = MedioContacto.desde(nuevoMedio);
        if (this.contactosDisponibles.contains(medio)) {
            throw new BusinessException("Ese medio de contacto ya está en tu lista.");
        }
        this.contactosDisponibles.add(medio);
    }

    public boolean tieneMedioDeContacto(MedioDeContacto medio) {
        return this.contactosDisponibles.contains(MedioContacto.desde(medio));
    }

    public void quitarMedioDeContacto(MedioDeContacto medio) {
        MedioContacto aQuitar = MedioContacto.desde(medio);
        if (this.contactosDisponibles.size() == 1) {
            throw new BusinessException("Tenés que tener al menos un medio de contacto: si no, no podemos avisarte nada.");
        }
        if (aQuitar.equals(this.medioPredeterminado)) {
            throw new BusinessException("Antes de quitarlo, elegí otro medio como predeterminado.");
        }
        boolean esElUnicoCorreo = "EMAIL".equals(aQuitar.getTipo()) && this.contactosDisponibles.stream()
                .filter(disponible -> "EMAIL".equals(disponible.getTipo())).count() == 1;
        if (esElUnicoCorreo) {
            throw new BusinessException("El correo es obligatorio: sumá otro correo antes de quitar este.");
        }
        this.contactosDisponibles.remove(aQuitar);
    }

    public MedioContacto medioDeContactoConId(Long id) {
        return this.contactosDisponibles.stream()
                .filter(medio -> id.equals(medio.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Ese medio de contacto no es tuyo o ya no existe."));
    }

    // Se apunta a la instancia que ya está en la lista, no a la recibida: la columna
    // medioPredeterminado_id tiene que referenciar una fila existente.
    public void cambiarMedioPredeterminado(MedioDeContacto medioExistente) {
        MedioContacto buscado = MedioContacto.desde(medioExistente);
        this.medioPredeterminado = this.contactosDisponibles.stream()
                .filter(medio -> medio.equals(buscado))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El medio debe estar registrado previamente."));
    }

    public void agregarDonaciones(CargaDonacion... donacionesNuevas) {
        Collections.addAll(this.donaciones, donacionesNuevas);
        // El dueño de la FK es cargaDonacion: sin esto la relación queda a medias al persistir.
        for (CargaDonacion carga : donacionesNuevas) {
            carga.setDonante(this);
        }
        this.fechaUltimaActividad = LocalDateTime.now();
    }

    // Desde cuándo se cuentan los días sin actividad: la última donación o, si todavía no donó,
    // el alta. Así un donante recién registrado (o importado del padrón) no está inactivo de entrada.
    public LocalDateTime referenciaDeActividad() {
        return fechaUltimaActividad != null ? fechaUltimaActividad : fechaDeAlta;
    }

    // Lleva más de 20 días sin actividad y todavía no se le avisó por este período.
    public boolean correspondeAvisarInactividad() {
        LocalDateTime referencia = this.referenciaDeActividad();
        return !referencia.isAfter(limiteDeInactividad())
                && (ultimoAvisoDeInactividad == null || ultimoAvisoDeInactividad.isBefore(referencia));
    }

    public void registrarAvisoDeInactividad(LocalDateTime cuando) {
        this.ultimoAvisoDeInactividad = cuando;
    }

    public static LocalDateTime limiteDeInactividad() {
        return LocalDateTime.now().minusDays(DIAS_PARA_INACTIVIDAD);
    }
}
