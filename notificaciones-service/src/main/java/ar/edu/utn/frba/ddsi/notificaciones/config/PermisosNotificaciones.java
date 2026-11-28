package ar.edu.utn.frba.ddsi.notificaciones.config;

import ar.edu.utn.frba.ddsi.common.seguridad.UsuarioAutenticado;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoPersona;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.NotificacionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.DONANTE;
import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.ENTIDAD;

// Un donante o una entidad solo leen su propia bandeja: el tipo de persona de la
// notificación tiene que coincidir con su rol y el personaId con el del token. La bandeja
// de administración la cubre el rol ADMIN en cada @PreAuthorize.
@Component("permisosNotificaciones")
public class PermisosNotificaciones {

    private final NotificacionRepository notificacionRepository;

    public PermisosNotificaciones(NotificacionRepository notificacionRepository) {
        this.notificacionRepository = notificacionRepository;
    }

    public boolean esSuBandeja(String tipoPersona, Long personaId) {
        UsuarioAutenticado usuario = usuarioActual();
        String tipo = TipoPersona.normalizar(tipoPersona);
        if (usuario == null || tipo == null || personaId == null) {
            return false;
        }
        return (DONANTE.equals(tipo) || ENTIDAD.equals(tipo)) && usuario.esPersona(tipo, personaId);
    }

    public boolean esDestinatario(Long notificacionId) {
        if (notificacionId == null) {
            return false;
        }
        return notificacionRepository.findById(notificacionId)
                .map(notificacion -> esSuBandeja(notificacion.getTipoPersona(), notificacion.getPersonaId()))
                .orElse(false);
    }

    private UsuarioAutenticado usuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario;
        }
        return null;
    }
}
