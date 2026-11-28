package ar.edu.utn.frba.ddsi.incentivos;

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

    private static final String BASE = "/incentivos-service";

    @Autowired
    private MockMvc mockMvc;


    @Test
    void sinTokenSeRechazaConUn401() throws Exception {
        mockMvc.perform(get(BASE + "/insignias/7"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void unDonanteNoPuedeVerLosIncentivosDeOtro() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/insignias/8"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }

    @Test
    void unaEntidadNoPuedeVerLosIncentivosAunqueCoincidaElId() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/misiones/7"), Roles.ENTIDAD, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonantePuedeConsultarSusPropiosIncentivos() throws Exception {
        // El donante 7 no existe en la base de test: el 404 prueba que pasó la autorización.
        mockMvc.perform(conToken(get(BASE + "/metricas-actividad/7"), Roles.DONANTE, 7))
                .andExpect(status().isNotFound());
    }

    @Test
    void unDonanteNoPuedeDispararLaSincronizacion() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/sincronizar-donantes"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElAdminAdministraElCatalogoDeMisiones() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/catalogo"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(post(BASE + "/catalogo/misiones/1/retirar"), Roles.SERVICIO, null))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(get(BASE + "/catalogo"), Roles.ADMIN, null))
                .andExpect(status().isOk());
    }

    @Test
    void elAdminPuedeConsultarIncentivosDeCualquierDonante() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/metricas-actividad/7"), Roles.ADMIN, null))
                .andExpect(status().isNotFound());
    }

    @Test
    void unDonanteNoPuedeVerLaAnaliticaDeOtro() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/analiticas/8"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeCambiarLaVisibilidadDeInsigniasAjenas() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/insignias/8/1/visibilidad").param("visible", "true"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void elPerfilPublicoLoPideElFrontYDa404SiElDonanteNoFiguroEnUnRanking() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donantes/7/perfil-publico"), Roles.ADMIN, null))
                .andExpect(status().isNotFound());
        mockMvc.perform(conToken(get(BASE + "/donantes/7/perfil-publico"), Roles.DONANTE, 7))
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
