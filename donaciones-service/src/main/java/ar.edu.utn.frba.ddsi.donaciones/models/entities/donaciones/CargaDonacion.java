package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

@Entity
@Table(name = "cargaDonacion")
@Getter
@Setter
public class CargaDonacion extends Persistente {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "donante_id", nullable = false)
    private Donante donante;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @OneToMany(mappedBy = "cargaDonacion", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<BienDonado> bienes = new ArrayList<>();

    @Column(name = "fechaDeCarga", nullable = false)
    private LocalDateTime fechaDeCarga;

    protected CargaDonacion() {
    }

    public CargaDonacion(Donante donante, String descripcion) {
        this(donante, descripcion, LocalDateTime.now());
    }

    public CargaDonacion(Donante donante, String descripcion, LocalDateTime fechaDeCarga) {
        this.donante = donante;
        this.descripcion = descripcion;
        this.fechaDeCarga = fechaDeCarga;
    }

    public void agregarBienes(BienDonado... bienesNuevos) {
        for (BienDonado bien : bienesNuevos) {
            bien.setCargaDonacion(this);
            this.bienes.add(bien);
        }
    }
}
