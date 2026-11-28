package ar.edu.utn.frba.ddsi.donaciones;

import org.junit.jupiter.api.Test;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Actuator escucha en un puerto propio que docker no publica. En el puerto público, el que
// llega desde afuera, /actuator no existe: ni el health con sus detalles ni las métricas.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "management.server.port=0")
@AutoConfigureMetrics
@ActiveProfiles("test")
class PuertoDeGestionTest {

    private final HttpClient cliente = HttpClient.newHttpClient();

    @LocalServerPort
    private int puertoPublico;

    @LocalManagementPort
    private int puertoDeGestion;

    @Test
    void actuatorTieneSuPropioPuerto() {
        assertNotEquals(puertoPublico, puertoDeGestion);
    }

    @Test
    void enElPuertoPublicoActuatorNoExiste() throws Exception {
        assertEquals(404, this.pedir(puertoPublico, "/actuator/health").statusCode());
        assertEquals(404, this.pedir(puertoPublico, "/actuator/health/liveness").statusCode());
        assertEquals(404, this.pedir(puertoPublico, "/actuator/prometheus").statusCode());
    }

    @Test
    void enElPuertoDeGestionElHealthcheckYPrometheusEntranSinToken() throws Exception {
        HttpResponse<String> vivo = this.pedir(puertoDeGestion, "/actuator/health/liveness");
        assertEquals(200, vivo.statusCode());
        assertTrue(vivo.body().contains("\"status\":\"UP\""));

        HttpResponse<String> metricas = this.pedir(puertoDeGestion, "/actuator/prometheus");
        assertEquals(200, metricas.statusCode());
        assertTrue(metricas.body().contains("application=\"donaciones-service\""));
    }

    // La cadena de seguridad también corre en el puerto de gestión: lo que no está habilitado
    // explícitamente sigue pidiendo token.
    @Test
    void enElPuertoDeGestionElRestoSiguePidiendoToken() throws Exception {
        assertEquals(401, this.pedir(puertoDeGestion, "/actuator/env").statusCode());
    }

    private HttpResponse<String> pedir(int puerto, String ruta) throws IOException, InterruptedException {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta)).GET().build();
        return cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
    }
}
