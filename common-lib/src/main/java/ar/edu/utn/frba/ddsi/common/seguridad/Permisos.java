package ar.edu.utn.frba.ddsi.common.seguridad;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

// Chequeos de "es dueño del dato" para usar desde @PreAuthorize, por ejemplo:
//   @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#id)")
// Está registrado como bean con el nombre "permisos".
public class Permisos {

    public boolean esDonante(Long donanteId) {
        return usuarioActual() != null && usuarioActual().esPersona(Roles.DONANTE, donanteId);
    }

    public boolean esEntidad(Long entidadId) {
        return usuarioActual() != null && usuarioActual().esPersona(Roles.ENTIDAD, entidadId);
    }

    public boolean esChofer(Long legajo) {
        return usuarioActual() != null && usuarioActual().esPersona(Roles.CHOFER, legajo);
    }

    private UsuarioAutenticado usuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario;
        }
        return null;
    }
}
