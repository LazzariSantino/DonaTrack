package ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "analiticaMensual",
       uniqueConstraints = @UniqueConstraint(columnNames = {"donante_id", "anioYMes"}),
       indexes = @Index(name = "idx_analiticaMensual_periodo", columnList = "anioYMes"))
@Getter
public class AnaliticaMensual extends Persistente {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id", nullable = false)
    private Donante donante;

    @Column(name = "anioYMes", length = 7, nullable = false)
    private YearMonth anioYMes;

    @Column(name = "misionesCompletadas", nullable = false)
    private int misionesCompletadas;

    @OneToMany(mappedBy = "analiticaMensual", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CargaDonacion> donacionesDelMes = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "analiticaEntidadAyudada",
            joinColumns = @JoinColumn(name = "analiticaMensual_id"))
    @Column(name = "entidad_id", nullable = false)
    private Set<Long> entidadesAyudadas = new HashSet<>();

    protected AnaliticaMensual() {
    }

    public AnaliticaMensual(Donante donante, YearMonth anioYMes) {
        this.donante = donante;
        this.anioYMes = anioYMes;
        this.misionesCompletadas = 0;
        this.donacionesDelMes = new ArrayList<>();
        this.entidadesAyudadas = new HashSet<>();
    }

    public int cantidadDonacionesEnElMes() {
        return this.donacionesDelMes.size();
    }

    public int cantidadEntidadesBeneficiariasAyudadasEnElMes() {
        return this.entidadesAyudadas.size();
    }

    public Set<Long> subcategoriasDonadasEnElMes() {
        return this.donacionesDelMes.stream()
                .flatMap(carga -> carga.getBienes().stream().map(BienDonado::getSubcategoriaId))
                .collect(Collectors.toSet());
    }

    public List<BienDonado> bienesDonadosEnElMes() {
        return this.donacionesDelMes.stream()
                .flatMap(carga -> carga.getBienes().stream())
                .toList();
    }

    public int cantidadSubcategoriasDistintasDonadas() {
        return this.subcategoriasDonadasEnElMes().size();
    }

    public double cantidadBienesDonadosEnElMes() {
        return this.bienesDonadosEnElMes().stream().mapToDouble(BienDonado::getCantidad).sum();
    }

    public void agregarCargaDonacion(CargaDonacion nuevaCarga) {
        this.donacionesDelMes.add(nuevaCarga);
        nuevaCarga.asignarAnalitica(this);
    }

    public void donacionEntregada(Long entidadBeneficiariaId) {
        this.entidadesAyudadas.add(entidadBeneficiariaId);
    }

    public void completarMision() {
        this.misionesCompletadas++;
    }
}
