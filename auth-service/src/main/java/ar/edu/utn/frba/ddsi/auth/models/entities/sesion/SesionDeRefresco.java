package ar.edu.utn.frba.ddsi.auth.models.entities.sesion;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;

// Un refresh token emitido. El token en sí no se guarda, sólo su hash (SHA-256): si se filtra
// la base, no sirve para entrar.
//
// Cada refresh usado se rota: queda marcado como rotado y se emite otro de la misma familia
// (la cadena de tokens que nace en un login). Si después aparece de nuevo un token ya rotado,
// alguien lo copió: se revoca toda la familia y hay que volver a entrar.
@Entity
@Table(name = "sesion_de_refresco", indexes = @Index(name = "idx_sesion_familia", columnList = "familia"))
@Getter
public class SesionDeRefresco extends Persistente {

    @Column(name = "hashDelToken", length = 64, nullable = false, unique = true)
    private String hashDelToken;

    @Column(name = "familia", length = 36, nullable = false)
    private String familia;

    @Column(name = "nombreDeUsuario", length = 30, nullable = false)
    private String nombreDeUsuario;

    @Column(name = "emitida", nullable = false)
    private Instant emitida;

    @Column(name = "vence", nullable = false)
    private Instant vence;

    @Column(name = "rotada")
    private Instant rotada;

    @Column(name = "revocada")
    private Instant revocada;

    protected SesionDeRefresco() {
    }

    public SesionDeRefresco(String hashDelToken, String familia, String nombreDeUsuario, Instant emitida, Instant vence) {
        this.hashDelToken = hashDelToken;
        this.familia = familia;
        this.nombreDeUsuario = nombreDeUsuario;
        this.emitida = emitida;
        this.vence = vence;
    }

    public boolean sirve(Instant ahora) {
        return revocada == null && vence.isAfter(ahora);
    }

    public boolean fueRotada() {
        return rotada != null;
    }

    // Dos pedidos de la misma sesión pueden refrescar a la vez con el mismo token: el segundo
    // llega cuando el primero ya lo rotó. Dentro de este margen no se toma como un robo.
    public boolean rotadaHaceMenosDe(Duration gracia, Instant ahora) {
        return rotada != null && ahora.isBefore(rotada.plus(gracia));
    }

    public void rotar(Instant ahora) {
        this.rotada = ahora;
    }
}
