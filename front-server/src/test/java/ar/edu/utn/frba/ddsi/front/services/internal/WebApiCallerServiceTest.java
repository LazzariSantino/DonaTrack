package ar.edu.utn.frba.ddsi.front.services.internal;

import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.front.exceptions.AccesoDenegadoException;
import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.frba.ddsi.front.exceptions.SesionVencidaException;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

// Un servicio colgado no puede demorar la página más que la espera que se le dio.
class WebApiCallerServiceTest {

    private HttpServer servicioLento;
    private WebApiCallerService api;
    private String url;

    @BeforeEach
    void levantar() throws IOException {
        servicioLento = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servicioLento.createContext("/lento", intercambio -> {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            responder(intercambio, "tarde");
        });
        servicioLento.createContext("/rapido", intercambio -> responder(intercambio, "enseguida"));
        servicioLento.createContext("/prohibido", intercambio -> responder(intercambio, 403, "{\"error\":\"forbidden\"}"));
        servicioLento.createContext("/sin-token", intercambio -> responder(intercambio, 401, "{\"error\":\"unauthorized\"}"));
        servicioLento.setExecutor(Executors.newCachedThreadPool());
        servicioLento.start();
        url = "http://localhost:" + servicioLento.getAddress().getPort();

        MockHttpServletRequest pedido = new MockHttpServletRequest();
        pedido.getSession(true).setAttribute(SesionService.ACCESS_TOKEN, "token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(pedido));
        api = new WebApiCallerService(mock(AuthApiService.class), mock(SesionService.class), mock(JwtTokens.class),
                WebClient.builder());
    }

    @AfterEach
    void bajar() {
        RequestContextHolder.resetRequestAttributes();
        servicioLento.stop(0);
    }

    @Test
    void siElServicioNoContestaATiempoSeCortaEnLaEsperaPedida() {
        long inicio = System.nanoTime();

        assertThrows(ServicioNoDisponibleException.class,
                () -> api.get(url + "/lento", String.class, Duration.ofMillis(500)));

        long demora = Duration.ofNanos(System.nanoTime() - inicio).toMillis();
        assertTrue(demora < 3000, "tardó " + demora + " ms");
    }

    @Test
    void siContestaATiempoDevuelveLaRespuesta() {
        assertEquals("enseguida", api.get(url + "/rapido", String.class, Duration.ofSeconds(2)));
    }

    @Test
    void siElServicioRespondeForbiddenEsAccesoDenegadoYNoServicioCaido() {
        assertThrows(AccesoDenegadoException.class, () -> api.get(url + "/prohibido", String.class));
    }

    @Test
    void siElServicioRespondeUnauthorizedYNoHayRefreshLaSesionVencio() {
        assertThrows(SesionVencidaException.class, () -> api.get(url + "/sin-token", String.class));
    }

    private static void responder(com.sun.net.httpserver.HttpExchange intercambio, String cuerpo) throws IOException {
        responder(intercambio, 200, cuerpo);
    }

    private static void responder(com.sun.net.httpserver.HttpExchange intercambio, int estado, String cuerpo) throws IOException {
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().add("Content-Type", "text/plain");
        intercambio.sendResponseHeaders(estado, bytes.length);
        intercambio.getResponseBody().write(bytes);
        intercambio.close();
    }
}
