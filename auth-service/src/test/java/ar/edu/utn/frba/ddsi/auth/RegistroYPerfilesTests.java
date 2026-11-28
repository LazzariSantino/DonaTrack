package ar.edu.utn.frba.ddsi.auth;

import ar.edu.utn.frba.ddsi.auth.security.JwtUtil;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// El registro y los perfiles nuevos atan una cuenta a una persona de donaciones-service: solo
// los pide el front con su token de servicio, y cada persona queda en una sola cuenta.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistroYPerfilesTests {

    private static final String USUARIOS = "/auth-service/usuarios";
    private static final String CONTRASENIA = "una-contrasenia-valida";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${donatrack.admin.nombre-de-usuario}")
    private String nombreAdmin;

    @Value("${donatrack.admin.contrasenia}")
    private String contraseniaAdmin;

    @Test
    void sinElTokenDelFrontNadiePuedeRegistrarseAtadoAUnaPersona() throws Exception {
        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(usuarioNuevo(), "DONANTE", 501L)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unaPersonaNoPuedeQuedarEnDosCuentas() throws Exception {
        registrar(usuarioNuevo(), "DONANTE", 502L).andExpect(status().isCreated());

        registrar(usuarioNuevo(), "DONANTE", 502L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Esa persona ya está asociada a otra cuenta"));
    }

    @Test
    void laDisponibilidadDiceSiElUsuarioYElCorreoEstanLibres() throws Exception {
        String usuario = usuarioNuevo();
        registrar(usuario, "DONANTE", 503L).andExpect(status().isCreated());

        mockMvc.perform(conServicio(get(USUARIOS + "/disponibilidad")
                        .param("nombreDeUsuario", usuario).param("email", "otro-" + usuario + "@donatrack.org")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreDeUsuarioLibre").value(false))
                .andExpect(jsonPath("$.emailLibre").value(true));
    }

    @Test
    void unDonanteSumaSuPerfilDeEntidadYEntraConLaMismaCuenta() throws Exception {
        String usuario = usuarioNuevo();
        registrar(usuario, "DONANTE", 504L).andExpect(status().isCreated());

        sumarPerfil(usuario, "ENTIDAD", 504L).andExpect(status().isCreated());

        String login = mockMvc.perform(post("/auth-service/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreDeUsuario\":\"" + usuario + "\",\"contrasenia\":\"" + CONTRASENIA + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> roles = JsonPath.read(login, "$.perfiles[*].rol");
        assertEquals(List.of("DONANTE", "ENTIDAD"), roles.stream().sorted().toList());
    }

    @Test
    void noSeSumaUnPerfilQueLaCuentaYaTiene() throws Exception {
        String usuario = usuarioNuevo();
        registrar(usuario, "ENTIDAD", 505L).andExpect(status().isCreated());

        sumarPerfil(usuario, "ENTIDAD", 506L).andExpect(status().isConflict());
    }

    @Test
    void laCuentaDelAdminNoSumaPerfilesDeDonanteNiDeEntidad() throws Exception {
        sumarPerfil(nombreAdmin, "DONANTE", 520L)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Las cuentas de administración y de chofer no suman otros perfiles"));
        sumarPerfil(nombreAdmin, "ENTIDAD", 521L).andExpect(status().isBadRequest());
    }

    @Test
    void conLaInvitacionSeSumaElPerfilDeDonanteALaCuentaDeEseCorreo() throws Exception {
        String usuario = usuarioNuevo();
        registrar(usuario, "ENTIDAD", 508L).andExpect(status().isCreated());

        sumarPerfilConCorreo(usuario, "DONANTE", 509L, usuario.toUpperCase() + "@donatrack.org")
                .andExpect(status().isCreated());
    }

    @Test
    void laInvitacionDeUnCorreoNoSePuedeUsarEnUnaCuentaAjena() throws Exception {
        String usuario = usuarioNuevo();
        registrar(usuario, "ENTIDAD", 510L).andExpect(status().isCreated());

        sumarPerfilConCorreo(usuario, "DONANTE", 511L, "otra-persona@donatrack.org")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Esa cuenta no es la del correo de la invitación"));
    }

    @Test
    void conElTokenDeUnUsuarioYNoElDeUnServicioSeRechazaConUn403() throws Exception {
        String login = mockMvc.perform(post("/auth-service/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreDeUsuario\":\"" + nombreAdmin + "\",\"contrasenia\":\"" + contraseniaAdmin + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessDelAdmin = JsonPath.read(login, "$.accessToken");

        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(usuarioNuevo(), "DONANTE", 512L))
                        .header("Authorization", "Bearer " + accessDelAdmin))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
        mockMvc.perform(post(USUARIOS + "/perfiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreDeUsuario\":\"admin\",\"rol\":\"DONANTE\",\"personaId\":513}")
                        .header("Authorization", "Bearer " + accessDelAdmin))
                .andExpect(status().isForbidden());
    }

    @Test
    void conUnTokenAdulteradoSeRechazaConUn401() throws Exception {
        String adulterado = jwtUtil.generarTokenDeServicio("front-server") + "x";

        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(usuarioNuevo(), "DONANTE", 514L))
                        .header("Authorization", "Bearer " + adulterado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void sumarUnPerfilTambienPideElTokenDelFront() throws Exception {
        mockMvc.perform(post(USUARIOS + "/perfiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreDeUsuario\":\"admin\",\"rol\":\"DONANTE\",\"personaId\":507}"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions registrar(String usuario, String rol, Long personaId) throws Exception {
        return mockMvc.perform(conServicio(post(USUARIOS).contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(usuario, rol, personaId))));
    }

    private ResultActions sumarPerfil(String usuario, String rol, Long personaId) throws Exception {
        return mockMvc.perform(conServicio(post(USUARIOS + "/perfiles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombreDeUsuario\":\"" + usuario + "\",\"rol\":\"" + rol + "\",\"personaId\":" + personaId + "}")));
    }

    private ResultActions sumarPerfilConCorreo(String usuario, String rol, Long personaId, String email) throws Exception {
        return mockMvc.perform(conServicio(post(USUARIOS + "/perfiles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombreDeUsuario\":\"" + usuario + "\",\"rol\":\"" + rol + "\",\"personaId\":" + personaId
                        + ",\"email\":\"" + email + "\"}")));
    }

    private MockHttpServletRequestBuilder conServicio(MockHttpServletRequestBuilder pedido) {
        return pedido.header("Authorization", "Bearer " + jwtUtil.generarTokenDeServicio("front-server"));
    }

    private String cuerpo(String usuario, String rol, Long personaId) {
        return "{\"nombreDeUsuario\":\"" + usuario + "\",\"email\":\"" + usuario + "@donatrack.org\","
                + "\"contrasenia\":\"" + CONTRASENIA + "\",\"rol\":\"" + rol + "\",\"personaId\":" + personaId + "}";
    }

    private String usuarioNuevo() {
        return "usuario-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
