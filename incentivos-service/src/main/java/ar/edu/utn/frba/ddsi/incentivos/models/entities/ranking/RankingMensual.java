package ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.ResourceNotFoundException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rankingMensual")
@Getter
public class RankingMensual extends Persistente {
    @Column(name = "anioYMes", length = 7, nullable = false, unique = true)
    private YearMonth periodo;

    @Column(name = "generadoEn", nullable = false)
    private LocalDateTime generadoEn;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "rankingMensual_id", nullable = false)
    @OrderBy("puesto ASC")
    private List<PosicionRanking> posiciones = new ArrayList<>();

    protected RankingMensual() {
    }

    public RankingMensual(YearMonth periodo) {
        this.periodo = periodo;
        this.generadoEn = LocalDateTime.now();
        this.posiciones = new ArrayList<>();
    }

    public void agregarPosicion(PosicionRanking posicion) {
        this.posiciones.add(posicion);
    }

    public List<PosicionRanking> obtenerTop3() {
        return this.posiciones.stream()
                .filter(posicion -> posicion.getPuesto() <= 3)
                .toList();
    }

    public int getPosicionByDonanteId(Long donanteId) {
        return this.posiciones.stream()
                .filter(posicion -> posicion.getDonante().getId().equals(donanteId))
                .map(PosicionRanking::getPuesto)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El donante con ID " + donanteId + " no se encuentra en el ranking de este mes."));
    }
}
