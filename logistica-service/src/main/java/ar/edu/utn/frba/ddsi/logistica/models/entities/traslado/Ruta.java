package ar.edu.utn.frba.ddsi.logistica.models.entities.traslado;

import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.ConMensajesPendientes;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.MensajePendiente;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import lombok.Getter;
import lombok.Setter;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Entity("rutas")
@Getter
public class Ruta implements ConMensajesPendientes {
    @Id
    @Setter
    private ObjectId id;
    private final ObjectId camionId;
    private final LocalDate fecha;
    private EstadoRuta estado;
    private LocalDateTime fechaInicio;
    private final List<Destino> destinosPendientes;
    private final List<Destino> destinosEntregados;
    private final List<Destino> destinosFallidos;
    private List<MensajePendiente> mensajesPendientes = new ArrayList<>();

    protected Ruta() {
        this.camionId = null;
        this.fecha = null;
        this.destinosPendientes = new ArrayList<>();
        this.destinosEntregados = new ArrayList<>();
        this.destinosFallidos = new ArrayList<>();
    }

    public Ruta(ObjectId camionId, LocalDate fecha) {
        this.id = null;
        this.camionId = camionId;
        this.fecha = fecha;
        this.estado = EstadoRuta.PLANIFICADA;
        this.destinosPendientes = new ArrayList<>();
        this.destinosEntregados = new ArrayList<>();
        this.destinosFallidos = new ArrayList<>();
    }

    public void agregarDestino(Destino destino) {
        if (this.estado != EstadoRuta.PLANIFICADA) {
            throw new IllegalStateException("Solo se pueden agregar destinos a una ruta PLANIFICADA");
        }
        destinosPendientes.add(destino);
    }

    public List<ObjectId> entregasPendientesIds() {
        return destinosPendientes.stream().map(Destino::getEntregaId).toList();
    }

    public List<ObjectId> todasLasEntregasIds() {
        return Stream.of(destinosPendientes, destinosEntregados, destinosFallidos)
                .flatMap(List::stream)
                .map(Destino::getEntregaId)
                .toList();
    }

    public boolean tienePendiente(ObjectId entregaId) {
        return destinosPendientes.stream().anyMatch(destino -> destino.esDe(entregaId));
    }

    public boolean estaPlanificada() {
        return this.estado == EstadoRuta.PLANIFICADA;
    }

    public boolean estaEnCurso() {
        return this.estado == EstadoRuta.EN_CURSO;
    }

    public boolean estaCompletada() {
        return this.estado == EstadoRuta.COMPLETADA;
    }

    public void iniciarRecorrido() {
        if (this.estado != EstadoRuta.PLANIFICADA) {
            throw new IllegalStateException("Solo se puede iniciar una ruta que esté en estado PLANIFICADA");
        }
        if (this.destinosPendientes.isEmpty()) {
            throw new IllegalStateException("No se puede iniciar una ruta sin destinos");
        }
        this.estado = EstadoRuta.EN_CURSO;
        this.fechaInicio = LocalDateTime.now();
    }

    public void marcarDestinoEntregado(ObjectId entregaId) {
        moverDestino(entregaId, this.destinosEntregados);
    }

    public void marcarDestinoFallido(ObjectId entregaId) {
        moverDestino(entregaId, this.destinosFallidos);
    }

    private void moverDestino(ObjectId entregaId, List<Destino> hacia) {
        if (!this.estaEnCurso()) {
            throw new IllegalStateException("Solo se pueden cerrar destinos de una ruta EN_CURSO, y está " + this.estado);
        }
        Optional<Destino> destino = this.destinosPendientes.stream()
                .filter(d -> d.esDe(entregaId))
                .findFirst();
        if (destino.isEmpty()) {
            throw new IllegalArgumentException("La entrega " + entregaId + " no es un destino pendiente de la ruta " + this.id);
        }
        this.destinosPendientes.remove(destino.get());
        hacia.add(destino.get());
        if (this.destinosPendientes.isEmpty()) {
            this.estado = EstadoRuta.COMPLETADA;
        }
    }
}
