package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.common.seguridad.UsuarioAutenticado;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.ADMIN;
import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.DONANTE;
import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.ENTIDAD;
import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.SERVICIO;

// Chequeos de "es dueño" que necesitan consultar datos de este servicio: de quién es una
// donación o una necesidad dada solo su id. Se usan desde @PreAuthorize en los controllers.
// Si el recurso no existe devuelven false: el pedido se rechaza con 403 en vez de revelar
// qué ids existen.
@Component("permisosDonaciones")
public class PermisosDonaciones {

    private final DonacionRepository donacionRepository;
    private final NecesidadRepository necesidadRepository;

    public PermisosDonaciones(DonacionRepository donacionRepository, NecesidadRepository necesidadRepository) {
        this.donacionRepository = donacionRepository;
        this.necesidadRepository = necesidadRepository;
    }

    public boolean veQuienHizoCadaCambio() {
        UsuarioAutenticado usuario = usuarioActual();
        return usuario != null && (usuario.tieneRol(ADMIN) || usuario.tieneRol(SERVICIO));
    }

    public boolean esDuenioDeDonacion(Long donacionId) {
        UsuarioAutenticado usuario = usuarioActual();
        if (usuario == null || donacionId == null || !usuario.tieneRol(DONANTE)) {
            return false;
        }
        return donacionRepository.findById(donacionId)
                .map(donacion -> usuario.esPersona(DONANTE, donacion.getDonante().getId()))
                .orElse(false);
    }

    // La entidad que recibe una donación (la de la necesidad a la que se asignó) puede verla
    // y seguir su historial, pero no modificarla.
    public boolean esEntidadDestinataria(Long donacionId) {
        UsuarioAutenticado usuario = usuarioActual();
        if (usuario == null || donacionId == null || !usuario.tieneRol(ENTIDAD)) {
            return false;
        }
        return necesidadRepository.findByDonacionAsignada(donacionId)
                .map(necesidad -> usuario.esPersona(ENTIDAD, necesidad.getEntidadNecesitada().getId()))
                .orElse(false);
    }

    public boolean esDuenioDeNecesidad(Long necesidadId) {
        UsuarioAutenticado usuario = usuarioActual();
        if (usuario == null || necesidadId == null || !usuario.tieneRol(ENTIDAD)) {
            return false;
        }
        return necesidadRepository.findById(necesidadId)
                .map(necesidad -> usuario.esPersona(ENTIDAD, necesidad.getEntidadNecesitada().getId()))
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
