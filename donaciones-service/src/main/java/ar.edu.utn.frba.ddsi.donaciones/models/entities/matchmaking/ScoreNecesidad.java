package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Una fila = lo que un algoritmo opinó de una necesidad en una ejecución. Deja de ser
// record porque Hibernate necesita constructor sin argumentos; los accesores conservan
// el nombre que tenían como componentes.
@Entity
@Table(name = "scoreNecesidad", check = {
        @CheckConstraint(constraint = "score BETWEEN 0 AND 1"),
        @CheckConstraint(constraint = "posicion BETWEEN 1 AND 10")
})
public class ScoreNecesidad extends Persistente {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "algoritmo_id", nullable = false)
    private AlgoritmoAsignacion algoritmo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "necesidad_id", nullable = false)
    private Necesidad necesidad;

    @Column(name = "score", nullable = false)
    private double score;

    // El lugar en el ranking del algoritmo, ya filtrado y cortado en 10. Se guarda porque
    // una tabla no tiene orden: reordenar por score no lo recupera, y Subatendidos empata
    // todas las necesidades de una misma entidad.
    @Column(name = "posicion", nullable = false)
    private int posicion;

    protected ScoreNecesidad() {
    }

    public ScoreNecesidad(AlgoritmoAsignacion algoritmo, Necesidad necesidad, double score) {
        this.algoritmo = algoritmo;
        this.necesidad = necesidad;
        this.score = score;
    }

    public AlgoritmoAsignacion algoritmo() {
        return this.algoritmo;
    }

    public Necesidad necesidad() {
        return this.necesidad;
    }

    public double score() {
        return this.score;
    }

    public int posicion() {
        return this.posicion;
    }

    // La posición recién se conoce después de ordenar y cortar el ranking.
    void ubicarEn(int posicion) {
        this.posicion = posicion;
    }
}
