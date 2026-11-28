package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;

// Copia nombre, descripción y objetivo al completarse: editar la misión después no debe
// cambiar lo que dice haber logrado quien ya la cumplió.
@Entity
@Table(name = "misionCompletada")
@Getter
public class MisionCompletada extends Persistente {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id", nullable = false)
    private Donante donante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mision_id", nullable = false)
    private Mision mision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    private CategoriaDonante categoria;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "insignia_id")
    private Insignia insignia;

    @Column(name = "nombre", length = 255, nullable = false)
    private String nombre;

    @Column(name = "descripcion", length = 255, nullable = false)
    private String descripcion;

    @Column(name = "objetivo", nullable = false)
    private int objetivo;

    @Column(name = "fechaCompletada", nullable = false)
    private LocalDateTime fechaCompletada;

    protected MisionCompletada() {
    }

    public MisionCompletada(Donante donante, Mision mision, CategoriaDonante categoria) {
        this.donante = donante;
        this.mision = mision;
        this.categoria = categoria;
        this.insignia = mision.getInsignia();
        this.nombre = mision.getNombre();
        this.descripcion = mision.getDescripcion();
        this.objetivo = mision.getObjetivo();
        this.fechaCompletada = LocalDateTime.now();
    }
}
