package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Table(name = "progresoMision")
@Getter
public class ProgresoMision extends Persistente {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id", nullable = false, unique = true)
    private Donante donante;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "mision_id", nullable = false)
    private Mision mision;

    @Column(name = "progreso", nullable = false)
    private int progresoActual;

    @Column(name = "fechaInicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fechaUltimaActualizacion", nullable = false)
    private LocalDateTime fechaUltimaActualizacion;

    protected ProgresoMision() {
    }

    public ProgresoMision(Donante donante, Mision mision) {
        this.donante = donante;
        this.mision = mision;
        this.progresoActual = 0;
        this.fechaInicio = LocalDateTime.now();
        this.fechaUltimaActualizacion = LocalDateTime.now();
    }

    // Se reusa el objeto en vez de reemplazarlo: Hibernate inserta el nuevo antes de borrar
    // el anterior, y dos filas con el mismo donante_id chocan contra el índice único.
    public void comenzar(Mision nuevaMision) {
        this.mision = nuevaMision;
        this.progresoActual = 0;
        this.fechaInicio = LocalDateTime.now();
        this.fechaUltimaActualizacion = LocalDateTime.now();
    }

    public int calcularProgresoRestante() {
        return this.mision.getObjetivo() - this.progresoActual;
    }

    public void registrarNuevaCargaDonacion(CargaDonacion nuevaCarga) {
        this.progresoActual += this.mision.getEstrategia().registrarNuevaCargaDonacion(this, nuevaCarga);
        this.fechaUltimaActualizacion = nuevaCarga.getFechaDeCarga() != null
                ? nuevaCarga.getFechaDeCarga() : LocalDateTime.now();
    }

    public void registrarDonacionExitosa() {
        int avance = this.mision.getEstrategia().registrarDonacionExitosa(this);
        if (avance != 0) {
            this.progresoActual += avance;
            this.fechaUltimaActualizacion = LocalDateTime.now();
        }
    }

    public void reiniciarProgreso() {
        this.progresoActual = 0;
        this.fechaUltimaActualizacion = LocalDateTime.now();
    }

    public void evaluarRachaPorPasoDelTiempo() {
        this.mision.getEstrategia().evaluarRachaPorPasoDelTiempo(this);
    }

    public boolean estaCompletada() {
        return this.progresoActual >= this.mision.getObjetivo();
    }
}
