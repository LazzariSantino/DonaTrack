package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas;

import java.io.Serializable;
import java.util.Objects;

// Clave compuesta
public class DonanteInsigniaId implements Serializable {

    private Long donante;
    private Long insignia;

    protected DonanteInsigniaId() {
    }

    public DonanteInsigniaId(Long donante, Long insignia) {
        this.donante = donante;
        this.insignia = insignia;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof DonanteInsigniaId clave)) {
            return false;
        }
        return Objects.equals(this.donante, clave.donante)
                && Objects.equals(this.insignia, clave.insignia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.donante, this.insignia);
    }
}
