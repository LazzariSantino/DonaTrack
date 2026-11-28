package ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;

@Entity
@Table(name = "posicionRanking",
       uniqueConstraints = {
               @UniqueConstraint(columnNames = {"rankingMensual_id", "donante_id"}),
               @UniqueConstraint(columnNames = {"rankingMensual_id", "puesto"})
       })
@Getter
public class PosicionRanking extends Persistente {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id", nullable = false)
    private Donante donante;

    @Column(name = "puesto", nullable = false)
    private int puesto;

    // Los cuatro valores que siguen se congelan al publicar el ranking y no se recalculan.
    @Column(name = "nombreDonante", length = 255, nullable = false)
    private String nombreDonante;

    @Column(name = "misionesCompletadas", nullable = false)
    private int misionesCompletadas;

    @Column(name = "donaciones", nullable = false)
    private int donaciones;

    @Column(name = "bienesAportados", nullable = false)
    private double bienesAportados;

    protected PosicionRanking() {
    }

    public PosicionRanking(Donante donante, int puesto, int misionesCompletadas,
                           int donaciones, double bienesAportados) {
        this.donante = donante;
        this.puesto = puesto;
        this.nombreDonante = donante.getNombre();
        this.misionesCompletadas = misionesCompletadas;
        this.donaciones = donaciones;
        this.bienesAportados = bienesAportados;
    }
}
