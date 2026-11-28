package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.common.limites.LimitadorDePedidos;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

// Rate limiting del front, por IP. Va dentro de la cadena de Spring Security, después del
// control de CSRF y antes del login, así que un intento de más ni siquiera llega a auth-service.
//  - Ingreso (POST /login): estricto, contra la fuerza bruta de contraseñas.
//  - Altas (registro y activación de cuenta): estricto, contra la creación masiva de cuentas.
//  - Páginas: un tope general por IP para todo lo demás. Los archivos estáticos no cuentan.
// Si se pasa, responde 429 con Retry-After y la pantalla de aviso (LimiteDePedidosController).
public class LimiteDePedidosFilter extends OncePerRequestFilter {

    public static final String VISTA = "/demasiados-pedidos";
    public static final String SEGUNDOS = LimiteDePedidosFilter.class.getName() + ".segundos";
    public static final String METRICA = "donatrack.limites.rechazos";

    private static final Set<String> RUTAS_DE_ALTA = Set.of("/registro", "/activar-cuenta", "/activar-cuenta/vincular");
    private static final List<String> ESTATICOS = List.of("/css/", "/js/", "/images/", "/vendor/", "/datos/",
            "/subidas/", "/favicon");

    private final LimitadorDePedidos ingresos;
    private final LimitadorDePedidos altas;
    private final LimitadorDePedidos paginas;
    private final MeterRegistry metricas;

    public LimiteDePedidosFilter(LimitadorDePedidos ingresos, LimitadorDePedidos altas,
                                 LimitadorDePedidos paginas, MeterRegistry metricas) {
        this.ingresos = ingresos;
        this.altas = altas;
        this.paginas = paginas;
        this.metricas = metricas;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = ruta(request);
        return ruta.startsWith("/actuator") || ESTATICOS.stream().anyMatch(ruta::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String ruta = ruta(request);
        String ip = request.getRemoteAddr();
        boolean esPost = "POST".equalsIgnoreCase(request.getMethod());

        if (esPost && ruta.equals("/login")) {
            if (this.rechazado(ingresos.intentar(ip), "ingreso", request, response)) {
                return;
            }
        } else if (esPost && RUTAS_DE_ALTA.contains(ruta)) {
            if (this.rechazado(altas.intentar(ip), "alta", request, response)) {
                return;
            }
        }
        if (this.rechazado(paginas.intentar(ip), "paginas", request, response)) {
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean rechazado(LimitadorDePedidos.Decision decision, String regla,
                              HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (decision.permitido()) {
            return false;
        }
        if (metricas != null) {
            metricas.counter(METRICA, "regla", regla).increment();
        }
        response.setStatus(429);
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(decision.segundosParaReintentar()));
        request.setAttribute(SEGUNDOS, decision.segundosParaReintentar());
        request.getRequestDispatcher(VISTA).forward(request, response);
        return true;
    }

    private static String ruta(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
