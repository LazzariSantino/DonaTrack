package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// El límite de ingresos con la cadena de seguridad real y un servidor de verdad: el intento
// de más pasa el control de CSRF, se frena antes del login y la pantalla del 429 se muestra
// aunque no haya sesión. Con 2 ingresos por minuto para no tener que hacer muchos pedidos.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes",
        "donatrack.limites.ingresos-por-minuto=2"})
class LimiteDeIngresosTest {

    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"");

    @LocalServerPort
    private int puerto;
    @MockitoBean
    private AuthApiService authApi;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;

    private final HttpClient navegador = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

    @Test
    void elTercerIntentoDeIngresoSeguidoMuestraLaPantallaDel429() throws Exception {
        String csrf = this.tokenCsrfDelLogin();

        assertNotEquals(429, this.ingresar(csrf).statusCode());
        assertNotEquals(429, this.ingresar(csrf).statusCode());

        HttpResponse<String> tercero = this.ingresar(csrf);
        assertEquals(429, tercero.statusCode());
        // Una ficha vuelve cada 30 s; si los pedidos tardaron, ya se recuperó parte y falta menos.
        String reintento = tercero.headers().firstValue("Retry-After").orElseThrow();
        int segundos = Integer.parseInt(reintento);
        assertTrue(segundos >= 1 && segundos <= 30, "Retry-After fuera de rango: " + segundos);
        assertTrue(tercero.body().contains("Hiciste muchos intentos seguidos"));
        assertTrue(tercero.body().contains("Probá de nuevo en " + reintento + " segundos"));
    }

    // Sin token CSRF el pedido lo rechaza Spring Security antes del límite (responde 403 con la
    // página de sin permiso), así que no gasta intentos.
    @Test
    void sinElTokenCsrfNiSiquieraSeCuenta() throws Exception {
        for (int i = 0; i < 4; i++) {
            HttpResponse<String> respuesta = this.post("/login", "username=x&password=y");
            assertNotEquals(429, respuesta.statusCode());
            assertEquals(403, respuesta.statusCode());
        }
    }

    private String tokenCsrfDelLogin() throws Exception {
        HttpResponse<String> login = navegador.send(HttpRequest.newBuilder(this.uri("/login")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        Matcher token = CSRF.matcher(login.body());
        assertTrue(token.find(), "la página de login trae el token CSRF");
        return token.group(1);
    }

    private HttpResponse<String> ingresar(String csrf) throws Exception {
        return this.post("/login", "username=ana&password=equivocada&_csrf="
                + URLEncoder.encode(csrf, StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(String ruta, String formulario) throws Exception {
        return navegador.send(HttpRequest.newBuilder(this.uri(ruta))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formulario)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String ruta) {
        return URI.create("http://localhost:" + puerto + ruta);
    }
}
