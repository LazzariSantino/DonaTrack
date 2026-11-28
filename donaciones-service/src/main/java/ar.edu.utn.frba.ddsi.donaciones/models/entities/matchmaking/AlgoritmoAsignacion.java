package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

import java.util.Comparator;
import java.util.List;


@Entity
@Table(name = "algoritmoAsignacion", check = @CheckConstraint(constraint = "tipo IN "
        + "('PRIORIDAD_SUBATENDIDOS','COMPATIBILIDAD_SEMANTICA')"))
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo", length = 40)
public abstract class AlgoritmoAsignacion extends Persistente {
    @Column(name = "factorSuavizado")
    private Double factorSuavizado;

    protected AlgoritmoAsignacion() {
    }

    protected AlgoritmoAsignacion(Long id, Double factorSuavizado) {
        this.setId(id);
        this.factorSuavizado = factorSuavizado;
    }

    public Double getFactorSuavizado() {
        return this.factorSuavizado;
    }

    protected void cambiarFactorSuavizado(Double factorSuavizado) {
        this.factorSuavizado = factorSuavizado;
    }

    // Los parámetros viven en la fila del algoritmo y los edita el admin. Al arrancar, los
    // que todavía no tienen valor toman los del application.properties.
    public final void completarParametrosFaltantesCon(AlgoritmoAsignacion porDefecto) {
        if (porDefecto.getClass() != this.getClass()) {
            throw new IllegalArgumentException("Los parámetros por defecto tienen que ser del mismo algoritmo");
        }
        this.completarParametrosFaltantes(porDefecto);
    }

    protected abstract void completarParametrosFaltantes(AlgoritmoAsignacion porDefecto);

    public abstract String nombre();

    public abstract String descripcion();

    public final Ranking obtenerRanking(Donacion donacion, List<Necesidad> candidatas) {
        if (candidatas.isEmpty()) {
            return new Ranking(this, List.of());
        }
        List<ScoreNecesidad> top10 = candidatas.stream()
                .map(necesidad -> new ScoreNecesidad(this, necesidad, calcularScore(donacion, necesidad)))
                .filter(match -> match.score() > 0.0)
                .sorted(Comparator.comparingDouble(ScoreNecesidad::score).reversed())
                .limit(10)
                .toList();

        // La posición se asigna recién acá: es el lugar en el ranking ya ordenado y cortado.
        for (int i = 0; i < top10.size(); i++) {
            top10.get(i).ubicarEn(i + 1);
        }

        return new Ranking(this, top10);
    }

    protected abstract double calcularScore(Donacion donacion, Necesidad necesidad);
}
