package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Una corrida del matchmaking sobre una donación. Se guardan SIEMPRE los scores de todos
// los algoritmos: las coincidencias no son filas propias, se derivan de ellos.
@Entity
@Table(name = "ejecucionMatchmaking",
        check = @CheckConstraint(constraint = "origen IN ('AUTOMATICO','MANUAL')"))
public class ResultadoMatchmaking extends Persistente {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "donacion_id", nullable = false)
    private Donacion donacion;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen", length = 20, nullable = false)
    private OrigenEjecucion origen;

    // Desnormalizada: se puede derivar de coincidencias(), pero el DER le da columna y
    // ahorra recorrer los scores para responder la pregunta más frecuente.
    @Column(name = "huboCoincidencias", nullable = false)
    private boolean huboCoincidencias;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "ejecucion_id")
    private List<ScoreNecesidad> scores = new ArrayList<>();

    protected ResultadoMatchmaking() {
    }

    public ResultadoMatchmaking(Donacion donacion, OrigenEjecucion origen, List<Ranking> rankings) {
        this.donacion = donacion;
        this.origen = origen;
        this.fecha = LocalDateTime.now();
        rankings.forEach(ranking -> this.scores.addAll(ranking.scores()));
        this.huboCoincidencias = !this.coincidencias().isEmpty();
    }

    public Donacion donacion() {
        return this.donacion;
    }

    public LocalDateTime fecha() {
        return this.fecha;
    }

    public OrigenEjecucion origen() {
        return this.origen;
    }

    public boolean huboCoincidencias() {
        return this.huboCoincidencias;
    }

    public List<ScoreNecesidad> scores() {
        return List.copyOf(this.scores);
    }

    // Necesidades que quedaron en el ranking de TODOS los algoritmos de esta ejecución,
    // con el promedio de sus scores. Antes vivía en Filtrador.calcularInterseccion().
    public List<Coincidencia> coincidencias() {
        long cantidadDeAlgoritmos = this.scores.stream()
                .map(ScoreNecesidad::algoritmo)
                .distinct()
                .count();


        if (cantidadDeAlgoritmos < 2) {
            return List.of();
        }

        Map<Necesidad, DoubleSummaryStatistics> estadisticasPorNecesidad = this.scores.stream()
                .collect(Collectors.groupingBy(
                        ScoreNecesidad::necesidad,
                        Collectors.summarizingDouble(ScoreNecesidad::score)
                ));

        return estadisticasPorNecesidad.entrySet().stream()
                .filter(entry -> entry.getValue().getCount() == cantidadDeAlgoritmos)
                .map(entry -> new Coincidencia(entry.getKey(), entry.getValue().getAverage()))
                .sorted(Comparator.comparingDouble(Coincidencia::score).reversed())
                .toList();
    }

    // Los mismos scores, reagrupados por algoritmo y en el orden en que se rankearon.
    public List<Ranking> rankingsIndividuales() {
        return this.scores.stream()
                .collect(Collectors.groupingBy(ScoreNecesidad::algoritmo))
                .entrySet().stream()
                .map(entry -> new Ranking(
                        entry.getKey(),
                        entry.getValue().stream()
                                .sorted(Comparator.comparingInt(ScoreNecesidad::posicion))
                                .toList()))
                .sorted(Comparator.comparing(ranking -> ranking.algoritmo().getId()))
                .toList();
    }
}
