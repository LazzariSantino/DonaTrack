package ar.edu.utn.frba.ddsi.logistica.models.entities.entregas;

import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.ConMensajesPendientes;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.MensajePendiente;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import lombok.Getter;
import lombok.Setter;
import org.bson.types.ObjectId;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity("entregas")
@Getter
public class Entrega implements ConMensajesPendientes {
    @Id
    @Setter
    private ObjectId id;
    private final Long entidadBeneficiariaId;
    private final List<Long> donacionIds;
    private final ObjectId camionId;
    private EstadoEntrega estado;
    private String motivoFallo;
    private final List<RegistroEstadoEntrega> historialEstados;
    private final List<FotoEntrega> fotos;
    private String tokenDeSeguimiento;
    private List<MensajePendiente> mensajesPendientes = new ArrayList<>();

    protected Entrega() {
        this.entidadBeneficiariaId = null;
        this.donacionIds = new ArrayList<>();
        this.camionId = null;
        this.historialEstados = new ArrayList<>();
        this.fotos = new ArrayList<>();
    }

    public Entrega(Long entidadBeneficiariaId, ObjectId camionId) {
        this.entidadBeneficiariaId = entidadBeneficiariaId;
        this.donacionIds = new ArrayList<>();
        this.camionId = camionId;
        this.estado = EstadoEntrega.PENDIENTE;
        this.historialEstados = new ArrayList<>();
        historialEstados.add(new RegistroEstadoEntrega(estado, LocalDateTime.now()));
        this.fotos = new ArrayList<>();
        this.tokenDeSeguimiento = UUID.randomUUID().toString();
    }

    public boolean estaPendiente() {
        return this.estado == EstadoEntrega.PENDIENTE;
    }

    public void cancelar() {
        if (this.estado != EstadoEntrega.PENDIENTE) {
            throw new IllegalStateException("Solo se puede cancelar una entrega PENDIENTE, y está " + this.estado);
        }
        this.estado = EstadoEntrega.CANCELADA;
        historialEstados.add(new RegistroEstadoEntrega(estado, LocalDateTime.now()));
    }

    public boolean estaEnTraslado() {
        return this.estado == EstadoEntrega.EN_TRASLADO;
    }

    public LocalDateTime fechaDelEstadoActual() {
        return this.historialEstados.isEmpty() ? null : this.historialEstados.getLast().getTimestamp();
    }

    public void agregarDonacionId(Long donacionId) {
        this.donacionIds.add(donacionId);
    }

    public void iniciarTraslado() {
        if (this.estado != EstadoEntrega.PENDIENTE) {
            throw new IllegalStateException(
                    "Solo se puede iniciar el traslado de una entrega que esté en estado PENDIENTE");
        }
        this.estado = EstadoEntrega.EN_TRASLADO;
        historialEstados.add(new RegistroEstadoEntrega(estado, LocalDateTime.now()));
    }

    public void confirmarRecepcion(List<String> urlsDeFotos) {
        if (this.estado != EstadoEntrega.EN_TRASLADO) {
            throw new IllegalStateException(
                    "Solo se puede confirmar la recepción de una entrega que esté en estado EN_TRASLADO");
        }
        List<String> urls = urlsDeFotos == null ? List.of() : urlsDeFotos.stream()
                .filter(url -> url != null && !url.isBlank())
                .map(String::trim)
                .toList();
        if (urls.isEmpty()) {
            throw new IllegalArgumentException("Para confirmar la recepción hay que subir al menos una foto de lo que llegó");
        }
        LocalDateTime ahora = LocalDateTime.now();
        this.estado = EstadoEntrega.ENTREGADA;
        historialEstados.add(new RegistroEstadoEntrega(estado, ahora));
        urls.forEach(url -> this.fotos.add(new FotoEntrega(url, ahora)));
    }

    public void marcarComoNoRecibida(String motivo) {
        if (this.estado != EstadoEntrega.EN_TRASLADO) {
            throw new IllegalStateException(
                    "Solo se puede marcar como no recibida una entrega que esté en estado EN_TRASLADO");
        }
        this.estado = EstadoEntrega.NO_RECIBIDA;
        this.motivoFallo = motivo;
        historialEstados.add(new RegistroEstadoEntrega(estado, LocalDateTime.now()));
    }

    public boolean estaNoRecibida() {
        return this.estado == EstadoEntrega.NO_RECIBIDA;
    }

    // Cierra el intento: lo que traía vuelve al depósito y la donación queda EN_DEPOSITO. La entrega
    // no vuelve a PENDIENTE, porque el camión ya la dio por fallida y no la va a llevar de nuevo.
    public void devolverADeposito() {
        if (this.estado != EstadoEntrega.NO_RECIBIDA) {
            throw new IllegalStateException(
                    "Solo se puede devolver a depósito una entrega que esté en estado NO_RECIBIDA");
        }
        this.estado = EstadoEntrega.DEVUELTA_A_DEPOSITO;
        historialEstados.add(new RegistroEstadoEntrega(estado, LocalDateTime.now()));
    }

    // Cierra el intento y deja las donaciones listas para que el próximo lote de planificación
    // las incluya de nuevo en una ruta, hacia la misma entidad.
    public void reprogramar() {
        if (this.estado != EstadoEntrega.NO_RECIBIDA) {
            throw new IllegalStateException(
                    "Solo se puede reprogramar una entrega que esté en estado NO_RECIBIDA");
        }
        this.estado = EstadoEntrega.CANCELADA;
        historialEstados.add(new RegistroEstadoEntrega(estado, LocalDateTime.now()));
    }

    public void agregarFoto(String url) {
        if (this.estado != EstadoEntrega.ENTREGADA) {
            throw new IllegalStateException(
                    "Solo se pueden cargar fotos de una entrega que esté en estado ENTREGADA");
        }
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("La URL de la foto es obligatoria");
        }
        this.fotos.add(new FotoEntrega(url.trim(), LocalDateTime.now()));
    }
}
