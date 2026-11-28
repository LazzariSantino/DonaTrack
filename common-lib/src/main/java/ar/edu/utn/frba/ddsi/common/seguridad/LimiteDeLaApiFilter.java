package ar.edu.utn.frba.ddsi.common.seguridad;

import ar.edu.utn.frba.ddsi.common.limites.LimitadorDePedidos;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

// Rate limiting de la API. Corre después del filtro JWT, así que ya sabe quién pide:
//  - con token, la cuenta es por usuario (sirve igual si el pedido viene del front o de
//    Postman por /api);
//  - sin token, por IP (los pedidos sin token casi siempre terminan en 401, pero igual
//    cuestan procesarlos).
// Los pedidos entre servicios (rol SERVICIO) no se limitan: son internos, y frenarlos
// cortaría una importación o la planificación. Tampoco /estado ni actuator.
public class LimiteDeLaApiFilter extends OncePerRequestFilter {

    public static final String METRICA = "donatrack.limites.rechazos";

    private final LimitadorDePedidos limitador;
    private final MeterRegistry metricas;

    public LimiteDeLaApiFilter(LimitadorDePedidos limitador, MeterRegistry metricas) {
        this.limitador = limitador;
        this.metricas = metricas;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return ruta.equals("/estado") || ruta.startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        String clave;
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario) {
            if (usuario.tieneRol(Roles.SERVICIO)) {
                chain.doFilter(request, response);
                return;
            }
            clave = "usuario:" + usuario.nombre();
        } else {
            clave = "ip:" + request.getRemoteAddr();
        }

        LimitadorDePedidos.Decision decision = limitador.intentar(clave);
        if (decision.permitido()) {
            chain.doFilter(request, response);
            return;
        }

        if (metricas != null) {
            metricas.counter(METRICA, "regla", "api").increment();
        }
        response.setStatus(429);
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(decision.segundosParaReintentar()));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"error\":\"too_many_requests\",\"message\":\"Hiciste demasiados pedidos seguidos. "
                + "Probá de nuevo en " + decision.segundosParaReintentar() + " segundos\",\"timestamp\":\""
                + Instant.now() + "\"}");
    }
}
