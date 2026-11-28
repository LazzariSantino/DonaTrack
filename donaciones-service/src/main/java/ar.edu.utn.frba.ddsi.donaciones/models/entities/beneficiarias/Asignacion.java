package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Optional;

@Entity
@Table(name = "asignacion")
@Getter
public class Asignacion extends Persistente {
    // UNIQUE: una donación que no entra completa se fracciona, así que nunca se asigna
    // la misma donación a dos necesidades.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "donacion_id", nullable = false, unique = true)
    private Donacion donacion;

    @Column(name = "fechaDeAsignacion", nullable = false)
    private LocalDateTime fechaDeAsignacion;

    // Desnormalizada a propósito: cantidadFaltante() la suma por cada asignación, y el
    // matchmaking la recorre una vez por donación y por necesidad en cada corrida.
    // Recalcularla obligaría a traer la donación y todos sus bienes cada vez.
    @Column(name = "cantidadAsignada", nullable = false)
    private double cantidadAsignada;

    protected Asignacion() {
    }

    public Asignacion(Donacion donacion) {
        this.donacion = donacion;
        this.fechaDeAsignacion = LocalDateTime.now();
        this.cantidadAsignada = donacion.cantBienesDonados();
    }

    public double cantidadAsignada() {
        return this.cantidadAsignada;
    }

    public boolean fueRecibidaDesde(LocalDateTime desde) {
        return this.donacion.fechaDeEntrega()
                .map(fecha -> desde == null || !fecha.isBefore(desde))
                .orElse(false);
    }

    public boolean fueRecibidaEntre(LocalDateTime desde, LocalDateTime hasta) {
        return this.donacion.fechaDeEntrega()
                .map(fecha -> !fecha.isBefore(desde) && fecha.isBefore(hasta))
                .orElse(false);
    }

    public Optional<LocalDateTime> fechaDeEntrega() {
        return this.donacion.fechaDeEntrega();
    }

    public boolean estaEnCamino() {
        return this.donacion.estaEnCamino();
    }
}
