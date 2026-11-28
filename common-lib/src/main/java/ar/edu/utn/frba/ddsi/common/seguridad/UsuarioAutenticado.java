package ar.edu.utn.frba.ddsi.common.seguridad;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

// Quién hace el pedido, según lo que dice el token. Para un servicio, nombre es el del
// servicio y personaId es null.
public record UsuarioAutenticado(String nombre, String rol, Long personaId) {

    public static Optional<UsuarioAutenticado> actual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario
                ? Optional.of(usuario) : Optional.empty();
    }

    public boolean tieneRol(String esperado) {
        return esperado.equals(rol);
    }

    // Un donante o una entidad operan en nombre de una persona dada de alta en
    // donaciones-service: personaId es el id de ese donante o de esa entidad.
    public boolean esPersona(String rolEsperado, Long id) {
        return tieneRol(rolEsperado) && personaId != null && personaId.equals(id);
    }
}
