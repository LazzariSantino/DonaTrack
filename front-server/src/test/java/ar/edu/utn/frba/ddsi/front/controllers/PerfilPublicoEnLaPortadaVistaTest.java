package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.incentivo.InsigniaPublicaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.PosicionRankingResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.front.services.DestacadosDeLaPortada;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class PerfilPublicoEnLaPortadaVistaTest {

    private static final PerfilPublicoResponse BEATRIZ = new PerfilPublicoResponse(7L, "Beatriz Gómez", "Sostenedor", 4,
            List.of(new InsigniaPublicaResponse("Empuje", "Por una primera donación de volumen.",
                    "/subidas/insignias/empuje.png", LocalDateTime.of(2026, 4, 2, 10, 0))),
            LocalDateTime.of(2026, 3, 10, 12, 0), 9, 1500.0, 2);

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private IncentivosApiService incentivosApi;
    @MockitoBean
    private SesionService sesionService;
    @MockitoBean
    private DestacadosDeLaPortada destacados;

    @BeforeEach
    void conUnPodioDeTres() {
        when(incentivosApi.ultimoRanking()).thenReturn(new RankingMensualResponse("2026-10", LocalDateTime.now(), List.of(
                new PosicionRankingResponse(1, 7L, "Beatriz Gómez", "Sostenedor", 4, 9, 1500, List.of("Empuje")),
                new PosicionRankingResponse(2, 8L, "Alberto Ruiz", "Colaborador", 3, 5, 200, List.of()),
                new PosicionRankingResponse(3, 9L, "Carla Paz", "Colaborador", 2, 4, 90, List.of()))));
        when(incentivosApi.perfilPublico(7L)).thenReturn(BEATRIZ);
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void losNombresDelPodioAbrenSuPerfil() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("href=\"/?perfil=7#ranking\""),
                        containsString("href=\"/?perfil=8#ranking\""),
                        not(containsString("id=\"modal-perfil-publico\"")))));
    }

    @Test
    void sinSesionSeVeLaVersionRecortadaConLaInvitacion() throws Exception {
        mvc.perform(get("/").param("perfil", "7"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"modal-perfil-publico\""),
                        containsString("Sostenedor"),
                        containsString("src=\"/subidas/insignias/empuje.png\""),
                        containsString("Registrate"),
                        not(containsString("Dona desde")),
                        not(containsString("1.500 bienes")),
                        not(containsString("Mejor puesto")),
                        not(containsString("Por una primera donación de volumen.")),
                        not(containsString("Desde abril 2026")))));
    }

    @Test
    void sinSesionNoSeAbreElPerfilDeAlguienFueraDelPodio() throws Exception {
        mvc.perform(get("/").param("perfil", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Este perfil no está disponible.")));

        verify(incentivosApi, never()).perfilPublico(anyLong());
    }

    @Test
    void conSesionSeVeElPerfilCompleto() throws Exception {
        when(sesionService.rolActivo(any())).thenReturn("ENTIDAD");

        mvc.perform(get("/").param("perfil", "7"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Dona desde marzo 2026"),
                        containsString("1.500 bienes"),
                        containsString("Mejor puesto: 2°"),
                        containsString("Por una primera donación de volumen."),
                        not(containsString("Registrate</a> o")))));
    }

    @Test
    void conElPerfilAbiertoLaPortadaCargaLosEstilosDelModal() throws Exception {
        mvc.perform(get("/").param("perfil", "7"))
                .andExpect(content().string(containsString("/css/panel.css")));
        mvc.perform(get("/"))
                .andExpect(content().string(not(containsString("/css/panel.css"))));
    }

    @Test
    void unPerfilQueNoEsUnNumeroNoRompeLaPortada() throws Exception {
        mvc.perform(get("/").param("perfil", "abc"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Este perfil no está disponible.")));

        verify(incentivosApi, never()).perfilPublico(anyLong());
    }

    @Test
    void siIncentivosNoRespondeLaPortadaSigueYElPerfilNoEstaDisponible() throws Exception {
        when(incentivosApi.perfilPublico(7L)).thenThrow(new RuntimeException("caído"));

        mvc.perform(get("/").param("perfil", "7"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Este perfil no está disponible.")));
    }
}
