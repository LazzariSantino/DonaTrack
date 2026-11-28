package ar.edu.utn.frba.ddsi.front.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BarraFinalFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse respuesta,
                                    FilterChain cadena) throws ServletException, IOException {
        String ruta = pedido.getRequestURI();

        if (ruta.length() > 1 && ruta.endsWith("/") && !ruta.startsWith("//")) {
            String destino = UriComponentsBuilder
                    .fromPath(ruta.substring(0, ruta.length() - 1))
                    .query(pedido.getQueryString())
                    .build().toUriString();
            respuesta.setStatus(HttpStatus.PERMANENT_REDIRECT.value());
            respuesta.setHeader(HttpHeaders.LOCATION, destino);
            return;
        }
        cadena.doFilter(pedido, respuesta);
    }
}
