package ar.edu.utn.frba.ddsi.donaciones;

import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Rate limiting de la API: la cuenta es por usuario del token, y los pedidos entre
// servicios no se limitan. Con un límite de 5 por minuto para poder pasarlo en el test.
@SpringBootTest(properties = "donatrack.limites.api.pedidos-por-minuto=5")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LimiteDeLaApiTest {

    private static final String DONANTES = "/donaciones-service/donantes";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtTokens jwtTokens;
    @MockitoBean
    private ClienteDeAuth auth;

    @BeforeEach
    void clavesDeAuth() {
        AuthDePrueba.configurar(auth);
    }

    @Test
    void elSextoPedidoSeguidoDelMismoUsuarioRecibeUn429() throws Exception {
        String token = this.tokenDe("ana.limite");
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(get(DONANTES).header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
        }

        String reintento = mockMvc.perform(get(DONANTES).header("Authorization", "Bearer " + token))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("too_many_requests"))
                .andReturn().getResponse().getHeader("Retry-After");
        // Una ficha vuelve cada 12 s; si los pedidos tardaron, ya se recuperó parte y falta menos.
        int segundos = Integer.parseInt(reintento);
        assertTrue(segundos >= 1 && segundos <= 12, "Retry-After fuera de rango: " + segundos);

        // Otro usuario tiene su propia cuenta.
        mockMvc.perform(get(DONANTES).header("Authorization", "Bearer " + this.tokenDe("beto.limite")))
                .andExpect(status().isOk());
    }

    @Test
    void losPedidosEntreServiciosNoSeLimitan() throws Exception {
        for (int i = 0; i < 20; i++) {
            mockMvc.perform(get(DONANTES).header("Authorization", "Bearer " + jwtTokens.tokenDeServicio()))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void elEstadoNoSeLimita() throws Exception {
        for (int i = 0; i < 20; i++) {
            int estado = mockMvc.perform(get("/estado")).andReturn().getResponse().getStatus();
            assertNotEquals(429, estado);
        }
    }

    private String tokenDe(String usuario) {
        return AuthDePrueba.firmar(Jwts.builder()
                .subject(usuario)
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, Roles.ADMIN)
                .expiration(Date.from(Instant.now().plusSeconds(60))));
    }
}
