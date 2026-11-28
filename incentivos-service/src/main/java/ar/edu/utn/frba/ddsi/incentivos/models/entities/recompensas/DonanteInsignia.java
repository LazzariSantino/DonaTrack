package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "donanteInsignia")
@IdClass(DonanteInsigniaId.class)
@Getter
public class DonanteInsignia {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id", nullable = false)
    private Donante donante;

    @Id
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "insignia_id", nullable = false)
    private Insignia insignia;

    @Column(name = "obtenidaEn", nullable = false)
    private LocalDateTime obtenidaEn;

    @Setter
    @Column(name = "visible", nullable = false)
    private boolean visible = true;

    protected DonanteInsignia() {
    }

    public DonanteInsignia(Donante donante, Insignia insignia) {
        this.donante = donante;
        this.insignia = insignia;
        this.obtenidaEn = LocalDateTime.now();
        this.visible = true;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof DonanteInsignia obtenida)) {
            return false;
        }
        return Objects.equals(this.donante, obtenida.donante)
                && Objects.equals(this.insignia, obtenida.insignia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.donante, this.insignia);
    }
}
