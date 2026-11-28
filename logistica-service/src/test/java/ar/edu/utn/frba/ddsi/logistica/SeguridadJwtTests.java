package ar.edu.utn.frba.ddsi.logistica;

import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.BeforeEach;
import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prueba la cadena de seguridad completa (filtro JWT + @PreAuthorize) pegándole a los
// controllers reales. Los usuarios son tokens firmados como lo haría auth-service.
//
// Los casos que se autorizan no se prueban pegándole a Mongo: acá se verifican los rechazos
// y que el callback del proveedor de rutas llegue al controller sin token.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadJwtTests {

    @MockitoBean
    private ClienteDeAuth auth;

    @BeforeEach
    void clavesDeAuth() {
        AuthDePrueba.configurar(auth);
    }

    private static final String BASE = "/logistica-service";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokens jwtTokens;


    @Test
    void sinTokenSeRechazaConUn401() throws Exception {
        mockMvc.perform(get(BASE + "/camiones"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void unDonanteNoPuedeVerLosCamiones() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/camiones"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }

    @Test
    void soloElAdminPuedeCrearCamiones() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/camiones"), Roles.ENTIDAD, 3)
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(BASE + "/camiones")
                        .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio())
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadNoPuedeVerLasEntregasDeOtra() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/entregas/por-entidad/5"), Roles.ENTIDAD, 6))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadNoPuedeConfirmarUnaEntregaQueNoEsSuya() throws Exception {
        // El id no es un ObjectId válido: sin dueño conocido el acceso se niega.
        mockMvc.perform(conToken(post(BASE + "/entregas/123/confirmar"), Roles.ENTIDAD, 6))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedePlanificarRutas() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/rutas/planificar-ahora"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void elCallbackDelProveedorLlegaAlControllerSinToken() throws Exception {
        // Sin firma X-Signature el controller responde 401 con cuerpo vacío; si lo hubiera
        // frenado la seguridad, el cuerpo sería el JSON de error.
        mockMvc.perform(post(BASE + "/rutas/callback").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(""));
    }

    @Test
    void unChoferNoPuedeVerAOtroChofer() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/choferes/9"), Roles.CHOFER, 3))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(get(BASE + "/choferes/9/ruta"), Roles.CHOFER, 3))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeVerLaRutaDeUnChoferAunqueCoincidaElId() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/choferes/3/ruta"), Roles.DONANTE, 3))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElAdminAdministraLosChoferes() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/choferes"), Roles.CHOFER, 3))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(post(BASE + "/choferes"), Roles.ENTIDAD, 3)
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unChoferNoPuedeOperarSobreRutasEntregasNiCamionesQueNoSonSuyos() throws Exception {
        // Ids que no son ObjectId válidos: sin camión conocido el acceso se niega.
        mockMvc.perform(conToken(post(BASE + "/rutas/123/iniciar"), Roles.CHOFER, 3))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(post(BASE + "/entregas/123/no-recibida"), Roles.CHOFER, 3)
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(get(BASE + "/camiones/123"), Roles.CHOFER, 3))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadNoPuedeSubirFotosAUnaEntregaQueNoEsSuya() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/entregas/123/fotos"), Roles.ENTIDAD, 6)
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadNoPuedeVerLaEntregaDeUnaDonacion() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/entregas/por-donacion/5"), Roles.ENTIDAD, 6))
                .andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder pedido, String rol, Integer personaId) {
        var token = Jwts.builder()
                .subject("usuario-de-prueba")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, rol)
                .expiration(Date.from(Instant.now().plusSeconds(60)));
        if (personaId != null) {
            token.claim(JwtTokens.CLAIM_PERSONA_ID, personaId);
        }
        return pedido.header("Authorization", "Bearer " + AuthDePrueba.firmar(token));
    }

}
