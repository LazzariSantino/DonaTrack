package ar.edu.utn.frba.ddsi.notificaciones;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prueba la cadena de seguridad completa (filtro JWT + @PreAuthorize) pegándole a los
// controllers reales. Los usuarios son tokens firmados como lo haría auth-service.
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

    private static final String BASE = "/notificaciones-service/notificaciones";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokens jwtTokens;


    @Test
    void sinTokenSeRechazaConUn401() throws Exception {
        mockMvc.perform(get(BASE))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void unDonanteNoPuedeVerLasNotificaciones() throws Exception {
        mockMvc.perform(conToken(get(BASE), Roles.DONANTE, 7))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }

    @Test
    void unaEntidadNoPuedeEnviarNotificaciones() throws Exception {
        mockMvc.perform(conToken(post(BASE), Roles.ENTIDAD, 3)
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElAdminPuedeBorrarNotificaciones() throws Exception {
        mockMvc.perform(conToken(delete(BASE + "/1"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(BASE + "/1").header("Authorization", "Bearer " + jwtTokens.tokenDeServicio()))
                .andExpect(status().isForbidden());
    }

    @Test
    void unServicioPuedeListarLasNotificaciones() throws Exception {
        mockMvc.perform(get(BASE).header("Authorization", "Bearer " + jwtTokens.tokenDeServicio()))
                .andExpect(status().isOk());
    }

    @Test
    void elAdminPuedeListarLasNotificaciones() throws Exception {
        mockMvc.perform(conToken(get(BASE), Roles.ADMIN, null))
                .andExpect(status().isOk());
    }

    @Test
    void unDonantePuedeLeerSuPropiaBandeja() throws Exception {
        mockMvc.perform(conToken(get(BASE).param("tipoPersona", "DONANTE").param("personaId", "7"), Roles.DONANTE, 7))
                .andExpect(status().isOk());
        mockMvc.perform(conToken(get(BASE + "/resumen").param("tipoPersona", "DONANTE").param("personaId", "7"),
                        Roles.DONANTE, 7))
                .andExpect(status().isOk());
    }

    @Test
    void unDonanteNoPuedeLeerLaBandejaDeOtro() throws Exception {
        mockMvc.perform(conToken(get(BASE).param("tipoPersona", "DONANTE").param("personaId", "8"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(post(BASE + "/leidas").param("tipoPersona", "DONANTE").param("personaId", "8"),
                        Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadNoPuedeLeerLaBandejaDeUnDonanteAunqueCoincidaElId() throws Exception {
        mockMvc.perform(conToken(get(BASE).param("tipoPersona", "DONANTE").param("personaId", "7"), Roles.ENTIDAD, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeLeerLaBandejaDeAdministracion() throws Exception {
        mockMvc.perform(conToken(get(BASE).param("tipoPersona", "ADMIN").param("personaId", "0"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeAbrirNiMarcarUnaNotificacionQueNoEsSuya() throws Exception {
        // La notificación 999 no existe: sin destinatario conocido el acceso se niega.
        mockMvc.perform(conToken(get(BASE + "/999"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(post(BASE + "/999/leida"), Roles.DONANTE, 7))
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
