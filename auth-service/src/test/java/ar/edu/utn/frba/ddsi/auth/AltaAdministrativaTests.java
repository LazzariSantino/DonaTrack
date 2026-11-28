package ar.edu.utn.frba.ddsi.auth;

import ar.edu.utn.frba.ddsi.auth.security.ClavesDeFirma;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// El alta y la baja de choferes las pide el panel de administración con el access token
// del administrador. Cualquier otro token, o ninguno, se rechaza.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AltaAdministrativaTests {

    private static final String ALTA = "/auth-service/usuarios/alta-administrativa";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClavesDeFirma claves;

    @Value("${donatrack.admin.nombre-de-usuario}")
    private String nombreAdmin;

    @Value("${donatrack.admin.contrasenia}")
    private String contraseniaAdmin;

    @Test
    void sinTokenSeRechaza() throws Exception {
        mockMvc.perform(altaDeChofer(41L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void conUnTokenVencidoSeRechaza() throws Exception {
        mockMvc.perform(altaDeChofer(45L).header("Authorization", "Bearer " + tokenDeAuth("ADMIN", "access", -60)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void conElTokenDeUnDonanteSeRechaza() throws Exception {
        mockMvc.perform(altaDeChofer(42L).header("Authorization", "Bearer " + tokenDeAuth("DONANTE", "access")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
        mockMvc.perform(delete(ALTA).param("rol", "CHOFER").param("personaId", "42")
                        .header("Authorization", "Bearer " + tokenDeAuth("DONANTE", "access")))
                .andExpect(status().isForbidden());
    }

    @Test
    void conElRefreshTokenDelAdminSeRechaza() throws Exception {
        String refresh = JsonPath.read(loginDelAdmin(), "$.refreshToken");

        mockMvc.perform(altaDeChofer(43L).header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elAdminDaDeAltaYDeBajaUnChofer() throws Exception {
        String access = JsonPath.read(loginDelAdmin(), "$.accessToken");

        mockMvc.perform(altaDeChofer(44L).header("Authorization", "Bearer " + access))
                .andExpect(status().isCreated());
        mockMvc.perform(delete(ALTA).param("rol", "CHOFER").param("personaId", "44")
                        .header("Authorization", "Bearer " + access))
                .andExpect(status().isNoContent());
    }

    private MockHttpServletRequestBuilder altaDeChofer(Long legajo) {
        String usuario = "chofer-" + UUID.randomUUID().toString().substring(0, 8);
        return post(ALTA).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombreDeUsuario\":\"" + usuario + "\",\"email\":\"" + usuario + "@donatrack.org\","
                        + "\"contrasenia\":\"una-contrasenia-valida\",\"rol\":\"CHOFER\",\"personaId\":" + legajo + "}");
    }

    private String loginDelAdmin() throws Exception {
        return mockMvc.perform(post("/auth-service/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreDeUsuario\":\"" + nombreAdmin + "\",\"contrasenia\":\"" + contraseniaAdmin + "\"}"))
                .andReturn().getResponse().getContentAsString();
    }

    private String tokenDeAuth(String rol, String tipo) {
        return tokenDeAuth(rol, tipo, 60);
    }

    private String tokenDeAuth(String rol, String tipo, long segundosDeVigencia) {
        return Jwts.builder()
                .header().keyId(claves.id()).and()
                .subject("usuario-de-prueba")
                .issuer("donatrack-auth-service")
                .claim("tipo", tipo)
                .claim("rol", rol)
                .claim("personaId", 7)
                .expiration(Date.from(Instant.now().plusSeconds(segundosDeVigencia)))
                .signWith(claves.privada(), Jwts.SIG.RS256)
                .compact();
    }
}
