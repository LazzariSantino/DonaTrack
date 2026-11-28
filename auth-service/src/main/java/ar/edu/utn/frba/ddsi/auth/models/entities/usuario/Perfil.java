package ar.edu.utn.frba.ddsi.auth.models.entities.usuario;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;

// Los diferentes perfiles de un mismo usuario
@Entity
@Table(name = "perfil", check = {
        @CheckConstraint(constraint = "rol IN ('DONANTE','ENTIDAD','ADMIN','CHOFER')")
})
@Getter
public class Perfil extends Persistente {

    @Enumerated(EnumType.STRING)
    @Column(name = "rol", length = 20, nullable = false)
    private Rol rol;

    @Column(name = "persona_id")
    private Long personaId;

    protected Perfil() {
    }

    public Perfil(Rol rol, Long personaId) {
        if (rol == null) {
            throw new IllegalArgumentException("El rol del perfil es obligatorio");
        }
        if (rol.representaAUnaPersona() && personaId == null) {
            throw new IllegalArgumentException("Un perfil " + rol + " debe indicar la persona que representa");
        }
        if (!rol.representaAUnaPersona() && personaId != null) {
            throw new IllegalArgumentException("Un perfil de administrador no representa a ninguna persona");
        }
        this.rol = rol;
        this.personaId = personaId;
    }

    public boolean esDeRol(Rol otro) {
        return this.rol == otro;
    }
}
