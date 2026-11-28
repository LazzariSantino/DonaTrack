package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.common.limites.LimitadorDePedidos;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimiteDePedidosFilterTest {

    private final SimpleMeterRegistry metricas = new SimpleMeterRegistry();
    // 5 ingresos, 3 altas y 10 páginas por minuto.
    private final LimiteDePedidosFilter filtro = new LimiteDePedidosFilter(
            new LimitadorDePedidos(5, Duration.ofMinutes(1)),
            new LimitadorDePedidos(3, Duration.ofMinutes(1)),
            new LimitadorDePedidos(10, Duration.ofMinutes(1)),
            metricas);

    @Test
    void elSextoIntentoDeIngresoSeguidoRecibeUn429() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertEquals(200, this.pedir("POST", "/login", "10.0.0.1").getStatus());
        }

        MockHttpServletResponse sexto = this.pedir("POST", "/login", "10.0.0.1");

        assertEquals(429, sexto.getStatus());
        // Una ficha vuelve cada 12 s; si los pedidos tardaron, ya se recuperó parte y falta menos.
        int segundos = Integer.parseInt(sexto.getHeader("Retry-After"));
        assertTrue(segundos >= 1 && segundos <= 12, "Retry-After fuera de rango: " + segundos);
        assertEquals(LimiteDePedidosFilter.VISTA, sexto.getForwardedUrl());
        assertEquals(1.0, metricas.counter(LimiteDePedidosFilter.METRICA, "regla", "ingreso").count());
    }

    @Test
    void elLimiteEsPorIp() throws Exception {
        for (int i = 0; i < 5; i++) {
            this.pedir("POST", "/login", "10.0.0.1");
        }

        assertEquals(429, this.pedir("POST", "/login", "10.0.0.1").getStatus());
        assertEquals(200, this.pedir("POST", "/login", "10.0.0.2").getStatus());
    }

    @Test
    void elRegistroYLaActivacionCompartenUnLimiteEstricto() throws Exception {
        this.pedir("POST", "/registro", "10.0.0.1");
        this.pedir("POST", "/activar-cuenta", "10.0.0.1");
        this.pedir("POST", "/activar-cuenta/vincular", "10.0.0.1");

        assertEquals(429, this.pedir("POST", "/registro", "10.0.0.1").getStatus());
        // Ver el formulario no gasta el límite de altas.
        assertEquals(200, this.pedir("GET", "/registro", "10.0.0.2").getStatus());
    }

    @Test
    void lasPaginasTienenUnTopeGeneral() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertEquals(200, this.pedir("GET", "/mapa", "10.0.0.1").getStatus());
        }

        assertEquals(429, this.pedir("GET", "/entidades", "10.0.0.1").getStatus());
        assertEquals(1.0, metricas.counter(LimiteDePedidosFilter.METRICA, "regla", "paginas").count());
    }

    @Test
    void losArchivosEstaticosYActuatorNoCuentan() throws Exception {
        for (int i = 0; i < 50; i++) {
            MockHttpServletResponse respuesta = this.pedir("GET", "/css/styles.css", "10.0.0.1");
            assertEquals(200, respuesta.getStatus());
            assertNull(respuesta.getForwardedUrl());
            this.pedir("GET", "/actuator/health/liveness", "10.0.0.1");
        }

        assertEquals(200, this.pedir("GET", "/mapa", "10.0.0.1").getStatus());
    }

    @Test
    void elPedidoRechazadoNoSigueLaCadena() throws Exception {
        for (int i = 0; i < 10; i++) {
            this.pedir("GET", "/mapa", "10.0.0.1");
        }
        MockHttpServletRequest pedido = this.pedido("GET", "/mapa", "10.0.0.1");
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(pedido, new MockHttpServletResponse(), cadena);

        assertNull(cadena.getRequest());
        assertNotNull(pedido.getAttribute(LimiteDePedidosFilter.SEGUNDOS));
    }

    private MockHttpServletResponse pedir(String metodo, String ruta, String ip) throws Exception {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(this.pedido(metodo, ruta, ip), respuesta, new MockFilterChain());
        return respuesta;
    }

    private MockHttpServletRequest pedido(String metodo, String ruta, String ip) {
        MockHttpServletRequest pedido = new MockHttpServletRequest(metodo, ruta);
        pedido.setRemoteAddr(ip);
        return pedido;
    }
}
