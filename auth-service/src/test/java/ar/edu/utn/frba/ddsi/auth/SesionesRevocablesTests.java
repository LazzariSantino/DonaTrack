package ar.edu.utn.frba.ddsi.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Refresh tokens revocables: se rotan en cada uso, el logout los revoca y reusar uno ya
// rotado revoca toda la sesión. Sin margen de gracia, para que el reuso se note enseguida
// (el margen lo prueba AuthFlujoTests).
@SpringBootTest(properties = "donatrack.sesiones.gracia-segundos=0")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SesionesRevocablesTests {

    private static final String AUTH = "/auth-service/auth";

    @Autowired
    private MockMvc mockMvc;

    @Value("${donatrack.admin.nombre-de-usuario}")
    private String nombreAdmin;

    @Value("${donatrack.admin.contrasenia}")
    private String contraseniaAdmin;

    @Test
    void cadaRefreshEntregaOtroRefreshTokenYElAnteriorDejaDeServir() throws Exception {
        String original = this.refreshDelLogin();

        String nuevo = this.refreshToken(this.refrescar(original).andExpect(status().isOk()));

        assertNotEquals(original, nuevo);
        this.refrescar(nuevo).andExpect(status().isOk());
    }

    // Si el token rotado vuelve a aparecer, alguien lo copió: se corta la sesión entera,
    // también para quien tenía el token nuevo.
    @Test
    void reusarUnRefreshTokenYaRotadoRevocaTodaLaSesion() throws Exception {
        String original = this.refreshDelLogin();
        String nuevo = this.refreshToken(this.refrescar(original));

        this.refrescar(original)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("invalid_credentials"));

        this.refrescar(nuevo).andExpect(status().isUnauthorized());
    }

    @Test
    void despuesDelLogoutElRefreshTokenNoSirve() throws Exception {
        String refresh = this.refreshDelLogin();

        this.logout(refresh).andExpect(status().isNoContent());

        this.refrescar(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void elLogoutRevocaTambienLosTokensQueSalieronDelMismoLogin() throws Exception {
        String original = this.refreshDelLogin();
        String nuevo = this.refreshToken(this.refrescar(original));

        this.logout(nuevo).andExpect(status().isNoContent());

        this.refrescar(nuevo).andExpect(status().isUnauthorized());
    }

    // Cerrar la sesión de otro login no afecta a las demás sesiones del mismo usuario.
    @Test
    void cadaLoginEsUnaSesionAparte() throws Exception {
        String deLaPc = this.refreshDelLogin();
        String delCelular = this.refreshDelLogin();

        this.logout(deLaPc);

        this.refrescar(delCelular).andExpect(status().isOk());
    }

    @Test
    void elLogoutConUnTokenDesconocidoOSinTokenNoDaPistas() throws Exception {
        this.logout("un-token-que-no-existe").andExpect(status().isNoContent());
        mockMvc.perform(post(AUTH + "/logout").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void cambiarDePerfilTambienRotaElRefreshToken() throws Exception {
        String original = this.refreshDelLogin();

        String nuevo = this.refreshToken(mockMvc.perform(post(AUTH + "/perfil").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + original + "\",\"rol\":\"ADMIN\"}"))
                .andExpect(status().isOk()));

        assertNotEquals(original, nuevo);
        this.refrescar(nuevo).andExpect(status().isOk());
    }

    // Si el perfil pedido no existe, no se rota nada: el refresh token sigue sirviendo.
    @Test
    void unCambioDePerfilRechazadoNoGastaElRefreshToken() throws Exception {
        String refresh = this.refreshDelLogin();

        mockMvc.perform(post(AUTH + "/perfil").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\",\"rol\":\"CHOFER\"}"))
                .andExpect(status().isBadRequest());

        this.refrescar(refresh).andExpect(status().isOk());
    }

    private String refreshDelLogin() throws Exception {
        return this.refreshToken(mockMvc.perform(post(AUTH + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreDeUsuario\":\"" + nombreAdmin + "\",\"contrasenia\":\"" + contraseniaAdmin + "\"}"))
                .andExpect(status().isOk()));
    }

    private ResultActions refrescar(String refreshToken) throws Exception {
        return mockMvc.perform(post(AUTH + "/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    private ResultActions logout(String refreshToken) throws Exception {
        return mockMvc.perform(post(AUTH + "/logout").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    private String refreshToken(ResultActions respuesta) throws Exception {
        return JsonPath.read(respuesta.andReturn().getResponse().getContentAsString(), "$.refreshToken");
    }
}
