package ar.edu.utn.frba.ddsi.donaciones;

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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

    private static final String BASE = "/donaciones-service";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokens jwtTokens;


    @Test
    void sinTokenSeRechazaConUn401() throws Exception {
        mockMvc.perform(get(BASE + "/donantes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void conUnTokenInvalidoSeRechazaConUn401() throws Exception {
        mockMvc.perform(get(BASE + "/donantes").header("Authorization", "Bearer esto-no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conUnRefreshTokenSeRechazaConUn401() throws Exception {
        String refresh = AuthDePrueba.firmar(Jwts.builder()
                .subject("juan")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, "refresh")
                .expiration(Date.from(Instant.now().plusSeconds(60))));

        mockMvc.perform(get(BASE + "/donantes").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conUnTokenVencidoSeRechazaConUn401() throws Exception {
        String vencido = AuthDePrueba.firmar(Jwts.builder()
                .subject("juan")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, Roles.ADMIN)
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60))));

        mockMvc.perform(get(BASE + "/donantes").header("Authorization", "Bearer " + vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elHolaDeLaPrimeraEntregaRespondeSinToken() throws Exception {
        mockMvc.perform(get("/hola"))
                .andExpect(status().isOk())
                .andExpect(content().string("Hola desde el servicio de Donaciones."));
    }

    @Test
    void elEstadoDelServicioEsPublico() throws Exception {
        int estado = mockMvc.perform(get("/estado")).andReturn().getResponse().getStatus();

        // Puede ser 200 o 503 según el health, pero nunca 401 ni 403.
        assertNotEquals(401, estado);
        assertNotEquals(403, estado);
    }

    @Test
    void elAdminPuedeListarDonantes() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donantes"), Roles.ADMIN, null))
                .andExpect(status().isOk());
    }

    @Test
    void unDonanteNoPuedeListarATodosLosDonantes() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donantes"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }

    @Test
    void unDonanteNoPuedeCrearDonantes() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/donantes"), Roles.DONANTE, 7)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Otro\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }

    @Test
    void unaEntidadNoPuedeCrearEntidades() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/entidades"), Roles.ENTIDAD, 3)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"razonSocial\":\"Otra\",\"altura\":100}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }

    @Test
    void unDonanteNoPuedeVerOtroDonante() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donantes/8"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonantePuedeConsultarSusPropiosDatos() throws Exception {
        // El donante 7 no existe en la base de test: el 404 prueba que pasó la autorización.
        mockMvc.perform(conToken(get(BASE + "/donantes/7"), Roles.DONANTE, 7))
                .andExpect(status().isNotFound());
    }

    @Test
    void unaEntidadNoPuedeVerUnDonanteAunqueCoincidaElId() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donantes/7"), Roles.ENTIDAD, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeCargarUnaDonacionAIdentidadDeOtro() throws Exception {
        String cuerpo = "{\"donanteId\":8,\"descripcion\":\"ropa\",\"bienes\":[]}";

        mockMvc.perform(conToken(post(BASE + "/donaciones"), Roles.DONANTE, 7)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeVerDonacionesAjenas() throws Exception {
        // La donación 999 no existe: sin dueño conocido el acceso se niega.
        mockMvc.perform(conToken(get(BASE + "/donaciones/999"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeUsarLosEndpointsInternos() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donaciones/pendientes-planificacion"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unServicioPuedeUsarLosEndpointsInternos() throws Exception {
        mockMvc.perform(get(BASE + "/donaciones/pendientes-planificacion")
                        .header("Authorization", "Bearer " + jwtTokens.tokenDeServicio()))
                .andExpect(status().isOk());
    }

    @Test
    void lasNecesidadesDeTodasLasEntidadesSonSoloParaElAdmin() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/necesidades"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(get(BASE + "/necesidades"), Roles.ENTIDAD, 3))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(get(BASE + "/necesidades"), Roles.ADMIN, 1))
                .andExpect(status().isOk());
    }

    @Test
    void unaEntidadSoloListaSusPropiasNecesidades() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/necesidades/por-entidad/3"), Roles.ENTIDAD, 3))
                .andExpect(status().isOk());
        mockMvc.perform(conToken(get(BASE + "/necesidades/por-entidad/4"), Roles.ENTIDAD, 3))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(get(BASE + "/necesidades/por-entidad/3/resumen"), Roles.ENTIDAD, 4))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadNoPuedeBorrarNecesidadesDeOtra() throws Exception {
        // La necesidad 999 no existe: sin dueño conocido el acceso se niega.
        mockMvc.perform(conToken(delete(BASE + "/necesidades/999"), Roles.ENTIDAD, 3))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElAdminPuedeCrearCategorias() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/categorias"), Roles.ENTIDAD, 3)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonantePuedeVerSusDonacionesPeroNoLasDeOtro() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donaciones/por-donante/7"), Roles.DONANTE, 7))
                .andExpect(status().isOk());
        mockMvc.perform(conToken(get(BASE + "/donaciones/por-donante/8"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadPuedeVerLasDonacionesQueRecibioPeroNoLasDeOtra() throws Exception {
        mockMvc.perform(conToken(get(BASE + "/donaciones/por-entidad/3"), Roles.ENTIDAD, 3))
                .andExpect(status().isOk());
        mockMvc.perform(conToken(get(BASE + "/donaciones/por-entidad/4"), Roles.ENTIDAD, 3))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDonanteNoPuedeTocarLosMediosDeContactoDeOtro() throws Exception {
        mockMvc.perform(conToken(post(BASE + "/donantes/8/medios-de-contacto"), Roles.DONANTE, 7)
                        .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(conToken(delete(BASE + "/donantes/8/medios-de-contacto/1"), Roles.DONANTE, 7))
                .andExpect(status().isForbidden());
    }

    @Test
    void unaEntidadNoPuedeVerUnaDonacionQueNoLeFueAsignada() throws Exception {
        // La donación 999 no existe: sin necesidad asignada no hay entidad destinataria.
        mockMvc.perform(conToken(get(BASE + "/donaciones/historial/999"), Roles.ENTIDAD, 3))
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
