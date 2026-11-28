package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Entity
@Table(name = "donacion", check = @CheckConstraint(constraint = "estadoFisico IS NULL OR estadoFisico IN ('USADO','NUEVO')"))
@Getter
public class Donacion extends Persistente {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "donante_id", nullable = false)
    private Donante donante;

    @Setter
    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "subcategoria_id", nullable = false)
    private Subcategoria subcategoria;

    // Sin orphanRemoval: fraccionar() saca bienes de esta donación para pasarlos a otra,
    // y borrarlos al desvincularlos perdería la fracción.
    @OneToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.EAGER)
    @JoinColumn(name = "donacion_id")
    private List<BienDonado> bienes = new ArrayList<>();

    @Column(name = "fechaVencimiento")
    private LocalDate fechaVencimiento;

    @Enumerated(EnumType.STRING)
    @Column(name = "estadoFisico", length = 20)
    private EstadoBien estadoFisico;

    // El estado actual no se desnormaliza en donacion: se deriva del último registro
    // del historial, tal como lo modela el DER.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "donacion_id")
    @OrderBy("fecha ASC, id ASC")
    private List<RegistroEstadoDonacion> historialEstados = new ArrayList<>();

    protected Donacion() {
    }

    public Donacion(Donante donante, String descripcion, Subcategoria subcategoria, List<BienDonado> bienes, LocalDate fechaVencimiento, EstadoBien estado) {
        this.donante = donante;
        this.descripcion = descripcion;
        this.subcategoria = subcategoria;
        if(bienes.isEmpty())
            throw new IllegalArgumentException("La lista de bienes no puede estar vacia");
        this.bienes = new ArrayList<>(bienes);
        this.fechaVencimiento = fechaVencimiento;
        this.estadoFisico = estado;
        this.historialEstados.add(new RegistroEstadoDonacion(EstadoDonacion.EN_DEPOSITO, LocalDateTime.now(), null));
    }

    private static final Map<EstadoDonacion, Set<EstadoDonacion>> TRANSICIONES_VALIDAS = Map.of(
            EstadoDonacion.EN_DEPOSITO, Set.of(EstadoDonacion.ASIGNACION_REALIZADA, EstadoDonacion.VENCIDA),
            EstadoDonacion.ASIGNACION_REALIZADA, Set.of(EstadoDonacion.LISTA_PARA_ENTREGAR, EstadoDonacion.VENCIDA),
            EstadoDonacion.LISTA_PARA_ENTREGAR, Set.of(EstadoDonacion.EN_TRASLADO, EstadoDonacion.ASIGNACION_REALIZADA,
                    EstadoDonacion.VENCIDA),
            EstadoDonacion.EN_TRASLADO, Set.of(EstadoDonacion.ENTREGADA, EstadoDonacion.ENTREGA_FALLIDA, EstadoDonacion.VENCIDA),
            // Administración revisa la entrega fallida y decide: vuelve al depósito o se reprograma
            // (queda asignada a la misma entidad para que el próximo lote la planifique).
            EstadoDonacion.ENTREGA_FALLIDA, Set.of(EstadoDonacion.EN_DEPOSITO, EstadoDonacion.ASIGNACION_REALIZADA),
            EstadoDonacion.ENTREGADA, Set.<EstadoDonacion>of(),
            EstadoDonacion.VENCIDA, Set.<EstadoDonacion>of()
    );

    private static final Set<EstadoDonacion> ESTADOS_EN_CAMINO = Set.of(
            EstadoDonacion.ASIGNACION_REALIZADA, EstadoDonacion.LISTA_PARA_ENTREGAR, EstadoDonacion.EN_TRASLADO);

    public RegistroEstadoDonacion getEstadoActual() {
        if (this.historialEstados.isEmpty()) {
            return null;
        }
        return this.historialEstados.get(this.historialEstados.size() - 1);
    }

    public boolean estaEn(EstadoDonacion estado) {
        return this.getEstadoActual().estado() == estado;
    }

    public boolean puedePasarA(EstadoDonacion estado) {
        return TRANSICIONES_VALIDAS.getOrDefault(this.getEstadoActual().estado(), Set.of()).contains(estado);
    }

    public boolean estaEnCamino() {
        return ESTADOS_EN_CAMINO.contains(this.getEstadoActual().estado());
    }

    public Optional<LocalDateTime> fechaDeEntrega() {
        if (!this.estaEn(EstadoDonacion.ENTREGADA)) {
            return Optional.empty();
        }
        return Optional.of(this.getEstadoActual().fecha());
    }

    public boolean estaMedidaEn(Unidad unidad) {
        return this.bienes.stream().allMatch(bien -> bien.getUnidad() == unidad);
    }

    // Que un bien durable no venza lo sabe su condición, no un chequeo de null.
    public boolean estaPorVencer(LocalDate fechaLimite) {
        return this.subcategoria.getCategoria().getCondicion().vencidoAl(this.fechaVencimiento, fechaLimite);
    }

    public void asignar() {
        modificarEstado(EstadoDonacion.ASIGNACION_REALIZADA);
    }

    public void prepararParaEntregar() {
        modificarEstado(EstadoDonacion.LISTA_PARA_ENTREGAR);
    }

    public void volverAPlanificar() {
        modificarEstado(EstadoDonacion.ASIGNACION_REALIZADA);
    }

    public void iniciarTraslado() {
        modificarEstado(EstadoDonacion.EN_TRASLADO);
    }

    public void confirmarEntrega() {
        modificarEstado(EstadoDonacion.ENTREGADA);
    }

    public void marcarEntregaFallida(String justificacion) {
        modificarEstado(
                EstadoDonacion.ENTREGA_FALLIDA,
                validarMotivo(justificacion, "La justificacion de entrega fallida es obligatoria")
        );
    }

    public void marcarComoVencida() {
        modificarEstado(EstadoDonacion.VENCIDA);
    }

    public void volverADeposito(String motivo) {
        modificarEstado(
                EstadoDonacion.EN_DEPOSITO,
                validarMotivo(motivo, "El motivo de retorno a deposito es obligatorio")
        );
    }

    private void modificarEstado(EstadoDonacion nuevoEstado) {
        modificarEstado(nuevoEstado, null);
    }

    private void modificarEstado(EstadoDonacion nuevoEstado, String motivo) {
        validarTransicion(nuevoEstado);
        this.historialEstados.add(new RegistroEstadoDonacion(nuevoEstado, LocalDateTime.now(), motivo));
    }

    public void agregarBienes(BienDonado... bienesNuevos) {
        Collections.addAll(this.bienes, bienesNuevos);
    }

    private void validarTransicion(EstadoDonacion nuevoEstado) {
        Objects.requireNonNull(nuevoEstado, "El nuevo estado es obligatorio");
        EstadoDonacion estadoVigente = this.getEstadoActual().estado();
        Set<EstadoDonacion> estadosPermitidos = TRANSICIONES_VALIDAS.getOrDefault(estadoVigente, Set.of());
        if (!estadosPermitidos.contains(nuevoEstado)) {
            throw new IllegalStateException(
                    "Transicion invalida desde " + estadoVigente + " hacia " + nuevoEstado
            );
        }
    }

    private String validarMotivo(String motivo, String mensaje) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return motivo.trim();
    }

    public double cantBienesDonados() {
        return this.bienes.stream().mapToDouble(BienDonado::getCantidad).sum();
    }

    public Donacion fraccionar(double cantidadRequerida) {
        if (!this.estaEn(EstadoDonacion.EN_DEPOSITO)) {
            throw new IllegalStateException("Solo se puede fraccionar una donación EN_DEPOSITO, y está "
                    + this.getEstadoActual().estado());
        }
        if (cantidadRequerida <= 0 || cantidadRequerida >= this.cantBienesDonados()) {
            throw new IllegalArgumentException("La cantidad a fraccionar debe ser mayor a cero y menor al total de la donación");
        }
        List<BienDonado> bienesExtraidos = new ArrayList<>();
        double cantidadFaltante = cantidadRequerida;

        Iterator<BienDonado> iterator = this.bienes.iterator();

        while (iterator.hasNext() && cantidadFaltante > 0) {
            BienDonado bienActual = iterator.next();
            double cantidadDisponible = bienActual.getCantidad();

            if (cantidadDisponible <= cantidadFaltante) {

                bienesExtraidos.add(bienActual);
                cantidadFaltante -= cantidadDisponible;

                iterator.remove();
            } else {
                bienActual.reducirCantidad(cantidadFaltante);

                BienDonado fraccion = bienActual.clonarConCantidad(cantidadFaltante);
                bienesExtraidos.add(fraccion);

                cantidadFaltante = 0;
            }
        }

        return new Donacion(
                this.donante,
                this.descripcion,
                this.subcategoria,
                bienesExtraidos,
                this.fechaVencimiento,
                this.estadoFisico
        );
    }
}
