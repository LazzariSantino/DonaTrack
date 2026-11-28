package ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion;

import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Entity("solicitudes_planificacion")
public class SolicitudPlanificacion {

    @Id
    @Getter
    private final String requestId;
    private final Map<String, DetalleEntregaPlanificada> entregasPorCodigo;
    @Getter
    private final LocalDateTime fechaCreacion;
    @Getter
    private final LocalDate fechaPlanificada;
    @Getter
    private EstadoSolicitudPlanificacion estado;
    @Getter
    private final List<String> codigosNoAsignados;
    @Getter
    private String motivoFallo;
    @Getter
    private final List<RegistroEstadoSolicitudPlanificacion> historialEstados;
    @Getter
    private int intento;
    private boolean noAsignadasReplanificadas;

    protected SolicitudPlanificacion() {
        this.requestId = null;
        this.entregasPorCodigo = new HashMap<>();
        this.fechaCreacion = null;
        this.fechaPlanificada = null;
        this.codigosNoAsignados = new ArrayList<>();
        this.historialEstados = new ArrayList<>();
    }

    public SolicitudPlanificacion(String requestId, Map<String, DetalleEntregaPlanificada> entregasPorCodigo,
                                  LocalDate fechaPlanificada) {
        this(requestId, entregasPorCodigo, fechaPlanificada, 0);
    }

    public SolicitudPlanificacion(String requestId, Map<String, DetalleEntregaPlanificada> entregasPorCodigo,
                                  LocalDate fechaPlanificada, int intento) {
        this.intento = intento;
        this.requestId = requestId;
        this.entregasPorCodigo = new HashMap<>(entregasPorCodigo);
        this.fechaCreacion = LocalDateTime.now();
        this.fechaPlanificada = fechaPlanificada;
        this.codigosNoAsignados = new ArrayList<>();
        this.estado = EstadoSolicitudPlanificacion.PENDIENTE;
        this.historialEstados = new ArrayList<>();
        this.historialEstados.add(new RegistroEstadoSolicitudPlanificacion(this.estado, this.fechaCreacion));
    }

    public Optional<DetalleEntregaPlanificada> buscarDetalle(String deliveryCode) {
        return Optional.ofNullable(entregasPorCodigo.get(deliveryCode));
    }

    public boolean estaPendiente() {
        return this.estado == EstadoSolicitudPlanificacion.PENDIENTE;
    }

    public List<Long> donacionIds() {
        return this.entregasPorCodigo.values().stream()
                .flatMap(detalle -> detalle.getDonacionIds().stream())
                .toList();
    }

    // Las entregas que el planificador no pudo ubicar hay que volver a planificarlas: quedan
    // marcadas hasta que se las manda en una solicitud nueva.
    public List<DetalleEntregaPlanificada> detallesNoAsignados() {
        return this.codigosNoAsignados.stream()
                .map(this.entregasPorCodigo::get)
                .filter(Objects::nonNull)
                .toList();
    }

    public boolean esperaReplanificacion() {
        return !this.codigosNoAsignados.isEmpty() && !this.noAsignadasReplanificadas;
    }

    public List<Long> donacionIdsNoAsignados() {
        return this.detallesNoAsignados().stream()
                .flatMap(detalle -> detalle.getDonacionIds().stream())
                .toList();
    }

    public void marcarNoAsignadasReplanificadas() {
        this.noAsignadasReplanificadas = true;
    }

    public void marcarCompletada(List<String> codigosNoAsignados) {
        this.codigosNoAsignados.addAll(codigosNoAsignados);
        this.estado = EstadoSolicitudPlanificacion.COMPLETADA;
        this.historialEstados.add(new RegistroEstadoSolicitudPlanificacion(this.estado, LocalDateTime.now()));
    }

    public void marcarFallida(String motivo) {
        this.estado = EstadoSolicitudPlanificacion.FALLIDA;
        this.motivoFallo = motivo;
        this.historialEstados.add(new RegistroEstadoSolicitudPlanificacion(this.estado, LocalDateTime.now()));
    }
}
