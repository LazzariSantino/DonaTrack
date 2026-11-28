package ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "cargaDonacion")
@Getter
public class CargaDonacion extends Persistente {
    // Único: si el mensaje llega repetido la base lo rechaza en vez de contar la donación dos veces.
    @Column(name = "idExterno", nullable = false, unique = true)
    private Long idExterno;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analiticaMensual_id", nullable = false)
    private AnaliticaMensual analiticaMensual;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @Column(name = "fechaCarga", nullable = false)
    private LocalDateTime fechaDeCarga;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "cargaDonacion_id", nullable = false)
    private List<BienDonado> bienes = new ArrayList<>();

    protected CargaDonacion() {
    }

    public CargaDonacion(Long idExterno, String descripcion, LocalDateTime fechaDeCarga) {
        this.idExterno = idExterno;
        this.descripcion = descripcion;
        this.fechaDeCarga = fechaDeCarga;
        this.bienes = new ArrayList<>();
    }

    void asignarAnalitica(AnaliticaMensual analiticaMensual) {
        this.analiticaMensual = analiticaMensual;
    }

    public void agregarBienes(List<BienDonado> nuevosBienes) {
        this.bienes.addAll(nuevosBienes);
    }

    public double cantidadDeBienes() {
        return this.bienes.stream().mapToDouble(BienDonado::getCantidad).sum();
    }

    public int cantidadCategoriasDonadas() {
        return this.bienes.stream()
                .map(BienDonado::getCategoriaId)
                .collect(Collectors.toSet())
                .size();
    }
}
