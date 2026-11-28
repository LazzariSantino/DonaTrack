package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.common.seguridad.UsuarioAutenticado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.ResponsableDelCambio;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class ResponsableDelPedidoFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        ResponsableDelCambio responsable = UsuarioAutenticado.actual()
                .map(usuario -> new ResponsableDelCambio(usuario.nombre(), usuario.rol()))
                .orElse(ResponsableDelCambio.SISTEMA);
        try (ResponsableDelCambio.Contexto ignorado = ResponsableDelCambio.mientras(responsable)) {
            chain.doFilter(request, response);
        }
    }
}
