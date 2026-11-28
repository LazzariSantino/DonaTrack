package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.converters.TipoNecesidadConverter;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Tabla única con discriminador: no hay tabla tipoNecesidad. La política va en la columna
// 'tipo' vía converter, y su estado (frecuencia y fechaInicio) en columnas nullables de acá.
@Entity
@Table(name = "necesidad", check = {
        @CheckConstraint(constraint = "tipo IN ('EXTRAORDINARIA','RECURRENTE')"),
        @CheckConstraint(constraint = "cantidadRequerida > 0"),
        @CheckConstraint(constraint = "unidad IN ('KILOGRAMOS','GRAMOS','LITROS','UNIDADES')")
})
@Getter
public class Necesidad extends Persistente {
    @Setter
    @Column(name = "descripcion", length = 255)
    private String descripcion;

    // Por qué se pide (una inundación, una mudanza). Solo lo tiene la extraordinaria.
    @Column(name = "motivo", length = 255)
    private String motivo;

    @Setter
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "subcategoria_id", nullable = false)
    private Subcategoria subcategoria;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "necesidad_id")
    private List<Asignacion> asignaciones = new ArrayList<>();

    @Setter
    @Column(name = "cantidadRequerida", nullable = false)
    private double cantidadRequerida;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "unidad", length = 20, nullable = false)
    private Unidad unidad;

    @Convert(converter = TipoNecesidadConverter.class)
    @Column(name = "tipo", length = 20, nullable = false)
    private TipoNecesidad tipo;

    // Solo tienen valor cuando el tipo es RECURRENTE.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "frecuencia_id")
    private Frecuencia frecuencia;

    @Column(name = "fechaInicio")
    private LocalDateTime fechaInicio;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "entidad_id", nullable = false)
    private EntidadBeneficiaria entidadNecesitada;

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    protected Necesidad() {
    }

    // Nace extraordinaria: es el tipo que no necesita datos extra. Para la otra variante
    // está hacerRecurrente(), que exige la frecuencia en el mismo movimiento.
    public Necesidad(String descripcion, Subcategoria subcategoria, double cantidadRequerida, Unidad unidad,
                     EntidadBeneficiaria entidad) {
        this.descripcion = descripcion;
        this.subcategoria = subcategoria;
        this.cantidadRequerida = cantidadRequerida;
        this.unidad = unidad;
        this.setEntidadNecesitada(entidad);
        this.hacerExtraordinaria(null);
    }

    // La entidad llega a sus donaciones recorriendo sus necesidades, así que las dos
    // puntas se mantienen sincronizadas al asignarla.
    public void setEntidadNecesitada(EntidadBeneficiaria entidad) {
        if (this.entidadNecesitada == entidad) {
            return;
        }
        if (this.entidadNecesitada != null) {
            this.entidadNecesitada.getNecesidades().remove(this);
        }
        this.entidadNecesitada = entidad;
        if (entidad != null) {
            entidad.getNecesidades().add(this);
        }
    }

    // El tipo ya no es un objeto con datos propios, así que cambiarlo implica mover también
    // las columnas de la recurrencia. Estos dos métodos reemplazan al viejo setTipo().
    public void hacerRecurrente(Frecuencia frecuencia) {
        if (frecuencia == null || frecuencia.cantidadDias() <= 0) {
            throw new IllegalArgumentException("La frecuencia de una necesidad recurrente debe ser de al menos 1 día");
        }
        // Si ya era recurrente se conserva el inicio del período en curso; si viene de
        // extraordinaria, el primer ciclo arranca hoy.
        if (!(this.tipo instanceof TipoRecurrente)) {
            this.fechaInicio = LocalDateTime.now();
        }
        this.tipo = new TipoRecurrente();
        this.frecuencia = frecuencia;
        this.motivo = null;
    }

    public void hacerExtraordinaria(String motivo) {
        this.tipo = new TipoExtraordinaria();
        this.motivo = motivo;
        this.frecuencia = null;
        this.fechaInicio = null;
    }

    public void darDeBaja(LocalDateTime cuando) {
        if (this.estaDadaDeBaja()) {
            throw new ConflictException("La necesidad ya estaba dada de baja");
        }
        if (this.tieneDonacionesEnCamino()) {
            throw new ConflictException("La necesidad tiene donaciones asignadas que todavía no se entregaron: "
                    + "se puede dar de baja cuando lleguen o se devuelvan al depósito");
        }
        this.fechaBaja = cuando;
    }

    public boolean estaDadaDeBaja() {
        return this.fechaBaja != null;
    }

    // Pasa al historial cuando la entidad la cerró o cuando una extraordinaria recibió todo.
    public boolean esPasada() {
        return this.estaDadaDeBaja() || this.tipo.terminoSuPedido(this);
    }

    public Optional<LocalDateTime> fechaDeCierre() {
        if (this.estaDadaDeBaja()) {
            return Optional.of(this.fechaBaja);
        }
        if (!this.tipo.terminoSuPedido(this)) {
            return Optional.empty();
        }
        return this.asignaciones.stream()
                .map(Asignacion::fechaDeEntrega)
                .flatMap(Optional::stream)
                .max(LocalDateTime::compareTo);
    }

    public List<PeriodoCumplido> periodosAnteriores() {
        return this.tipo.periodosAnteriores(this);
    }

    public boolean tieneDonacionesEnCamino() {
        return this.asignaciones.stream().anyMatch(Asignacion::estaEnCamino);
    }

    public Boolean estaSatisfecha() {
        return this.tipo.estaSatisfecha(this);
    }

    // La cobertura se mide con lo que la entidad ya recibió (Flujo 7).
    public double cantidadRecibida() {
        return this.tipo.cantidadRecibida(this);
    }

    public Double cantidadRecibidaEnElPeriodoAnterior() {
        return this.tipo.cantidadRecibidaEnElPeriodoAnterior(this);
    }

    // Asignado y todavía sin entregar, sea del período que sea: va a cubrir lo que falta
    // cuando llegue, así que el matchmaking no lo vuelve a ofrecer.
    public double cantidadEnCamino() {
        return this.asignaciones.stream()
                .filter(Asignacion::estaEnCamino)
                .mapToDouble(Asignacion::cantidadAsignada)
                .sum();
    }

    // Lo comprometido para el período: lo que ya llegó más lo que viene en camino. Lo vencido
    // o devuelto al depósito ya no cuenta.
    public double cantidadAsignada() {
        return this.cantidadRecibida() + this.cantidadEnCamino();
    }

    public double cantidadFaltante() {
        return Math.max(0, this.cantidadRequerida - this.cantidadRecibida());
    }

    public double cantidadPorAsignar() {
        return Math.max(0, this.cantidadFaltante() - this.cantidadEnCamino());
    }

    public boolean admiteAsignaciones() {
        return this.cantidadPorAsignar() > 0;
    }

    public int porcentajeCobertura() {
        if (this.cantidadRequerida <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.floor(this.cantidadRecibida() * 100 / this.cantidadRequerida));
    }

    public EstadoNecesidad estado() {
        if (this.estaSatisfecha()) {
            return EstadoNecesidad.SATISFECHA;
        }
        return this.cantidadRecibida() > 0 ? EstadoNecesidad.PARCIALMENTE_CUBIERTA : EstadoNecesidad.ABIERTA;
    }

    public LocalDateTime inicioDelPeriodo() {
        return this.tipo.inicioDelPeriodo(this);
    }

    public LocalDateTime proximaRenovacion() {
        return this.tipo.proximaRenovacion(this);
    }

    public void agregarAsignacion(Donacion donacion) {
        Asignacion asignacion = new Asignacion(donacion);
        this.asignaciones.add(asignacion);
    }

    public boolean tieneAsignada(Donacion donacion) {
        return this.asignaciones.stream()
                .anyMatch(asignacion -> asignacion.getDonacion().getId() != null
                        && asignacion.getDonacion().getId().equals(donacion.getId()));
    }

    public boolean quitarAsignacion(Donacion donacion) {
        return this.asignaciones.removeIf(asignacion -> asignacion.getDonacion().getId() != null
                && asignacion.getDonacion().getId().equals(donacion.getId()));
    }
}
