package ar.edu.utn.frba.ddsi.auth;

import ar.edu.utn.frba.ddsi.auth.exceptions.CredencialesInvalidasException;
import ar.edu.utn.frba.ddsi.auth.security.IdentidadDeGoogle;
import ar.edu.utn.frba.ddsi.auth.security.IdentidadesDeGoogle;
import ar.edu.utn.frba.ddsi.auth.security.JwtUtil;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IngresoConGoogleTests {

    private static final String LOGIN = "/auth-service/auth/login";
    private static final String LOGIN_GOOGLE = "/auth-service/auth/login/google";
    private static final String USUARIOS = "/auth-service/usuarios";
    private static final String GOOGLE = "/auth-service/usuarios/google";
    private static final String CONTRASENIA = "una-contrasenia-valida";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtUtil jwtUtil;
    @MockitoBean
    private IdentidadesDeGoogle google;

    @Test
    void quienSeRegistraConGoogleDespuesEntraConGoogle() throws Exception {
        String usuario = this.usuarioNuevo();
        this.googleDevuelve("token-" + usuario, "sub-" + usuario, usuario + "@gmail.com");

        this.registrar(usuario, "\"token-" + usuario + "\"").andExpect(status().isCreated());

        this.entrarConGoogle("token-" + usuario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreDeUsuario").value(usuario))
                .andExpect(jsonPath("$.tokens.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokens.rolActivo").value("DONANTE"));
    }

    @Test
    void elMismoCorreoSinVincularNoAlcanzaParaEntrar() throws Exception {
        String usuario = this.usuarioNuevo();
        this.registrar(usuario, null).andExpect(status().isCreated());
        this.googleDevuelve("token-" + usuario, "sub-" + usuario, usuario + "@donatrack.org");

        this.entrarConGoogle("token-" + usuario)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("google_sin_vincular"));
    }

    @Test
    void desdeLaSesionSeVinculaYSeDesvinculaLaCuentaDeGoogle() throws Exception {
        String usuario = this.usuarioNuevo();
        this.registrar(usuario, null).andExpect(status().isCreated());
        String acceso = this.accesoDe(usuario);
        this.googleDevuelve("token-" + usuario, "sub-" + usuario, usuario + "@gmail.com");

        mockMvc.perform(get(GOOGLE).header("Authorization", "Bearer " + acceso))
                .andExpect(jsonPath("$.vinculada").value(false));
        mockMvc.perform(put(GOOGLE).header("Authorization", "Bearer " + acceso)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"idToken\":\"token-" + usuario + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vinculada").value(true))
                .andExpect(jsonPath("$.correo").value(usuario + "@gmail.com"));
        this.entrarConGoogle("token-" + usuario).andExpect(status().isOk());

        mockMvc.perform(delete(GOOGLE).header("Authorization", "Bearer " + acceso)).andExpect(status().isNoContent());
        this.entrarConGoogle("token-" + usuario).andExpect(status().isNotFound());
    }

    @Test
    void unaCuentaDeGoogleNoSeVinculaADosCuentas() throws Exception {
        String primera = this.usuarioNuevo();
        String segunda = this.usuarioNuevo();
        this.googleDevuelve("token-compartido", "sub-" + primera, primera + "@gmail.com");
        this.registrar(primera, "\"token-compartido\"").andExpect(status().isCreated());
        this.registrar(segunda, null).andExpect(status().isCreated());

        mockMvc.perform(put(GOOGLE).header("Authorization", "Bearer " + this.accesoDe(segunda))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"idToken\":\"token-compartido\"}"))
                .andExpect(status().isConflict());
        this.registrar(this.usuarioNuevo(), "\"token-compartido\"").andExpect(status().isConflict());
    }

    @Test
    void unServicioNoPuedeVincularGoogle() throws Exception {
        mockMvc.perform(put(GOOGLE).header("Authorization", "Bearer " + jwtUtil.generarTokenDeServicio("front-server"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"idToken\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenQueGoogleNoConfirmaNoEntra() throws Exception {
        when(google.verificar("token-falso")).thenThrow(new CredencialesInvalidasException("Google no pudo confirmar tu identidad"));

        this.entrarConGoogle("token-falso").andExpect(status().isUnauthorized());
    }

    private void googleDevuelve(String token, String sub, String correo) {
        when(google.verificar(token)).thenReturn(new IdentidadDeGoogle(sub, correo, "Ana", "Suárez"));
    }

    private ResultActions entrarConGoogle(String token) throws Exception {
        return mockMvc.perform(post(LOGIN_GOOGLE).contentType(MediaType.APPLICATION_JSON)
                .content("{\"idToken\":\"" + token + "\"}"));
    }

    private ResultActions registrar(String usuario, String idTokenDeGoogle) throws Exception {
        return mockMvc.perform(post(USUARIOS).header("Authorization", "Bearer " + jwtUtil.generarTokenDeServicio("front-server"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombreDeUsuario\":\"" + usuario + "\",\"email\":\"" + usuario + "@donatrack.org\","
                        + "\"contrasenia\":\"" + CONTRASENIA + "\",\"rol\":\"DONANTE\",\"personaId\":"
                        + Math.abs(UUID.randomUUID().getMostSignificantBits() % 1_000_000_000L)
                        + ",\"idTokenDeGoogle\":" + idTokenDeGoogle + "}"));
    }

    private String accesoDe(String usuario) throws Exception {
        String respuesta = mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreDeUsuario\":\"" + usuario + "\",\"contrasenia\":\"" + CONTRASENIA + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.accessToken");
    }

    private String usuarioNuevo() {
        return "g-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
