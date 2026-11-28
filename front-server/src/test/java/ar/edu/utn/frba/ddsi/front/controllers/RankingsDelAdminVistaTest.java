package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.incentivo.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.PosicionRankingResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class RankingsDelAdminVistaTest {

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

    @BeforeEach
    void comoAdminConUnRankingDe25Donantes() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
        when(sesionService.rolActivo(any())).thenReturn("ADMIN");
        when(sesionService.perfilActivo(any())).thenReturn(Optional.of(PerfilDeSesion.de("ADMIN", null, "admin", null)));

        List<PosicionRankingResponse> posiciones = IntStream.rangeClosed(1, 25)
                .mapToObj(n -> new PosicionRankingResponse(n, (long) n, "Donante Numero" + n,
                        n == 1 ? "Transformador" : "Colaborador", 30 - n, 2, 10,
                        n == 1 ? List.of("Constancia") : List.of()))
                .toList();
        when(incentivosApi.periodosConRanking()).thenReturn(List.of("2026-10", "2026-09"));
        when(incentivosApi.rankingDe("2026-10")).thenReturn(new RankingMensualResponse("2026-10", LocalDateTime.now(), posiciones));
        when(incentivosApi.rankingDe("2026-09")).thenReturn(new RankingMensualResponse("2026-09", LocalDateTime.now(), posiciones));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void elUltimoRankingMuestraLosDiezPrimerosConSuCategoriaEInsignias() throws Exception {
        mvc.perform(get("/admin/rankings"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<span class=\"cat-donante\">Transformador</span>"),
                        containsString("<li>Constancia</li>"),
                        containsString("Los 10 primeros de 25 donantes."),
                        containsString("Ver el ranking completo"),
                        containsString("1–10 de 25"))));
    }

    @Test
    void elHistorialSePaginaDeADiez() throws Exception {
        mvc.perform(get("/admin/rankings").param("periodo", "2026-10").param("pagina", "3"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Donante Numero25"),
                        containsString("21–25 de 25"))));
    }

    @Test
    void unaPaginaFueraDeRangoMuestraLaUltima() throws Exception {
        mvc.perform(get("/admin/rankings").param("periodo", "2026-09").param("pagina", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("21–25 de 25"),
                        not(containsString("Donante Numero11<")))));
    }

    @Test
    void elNombreDeCadaDonanteAbreSuPerfilSinPerderElPeriodo() throws Exception {
        when(incentivosApi.perfilPublico(12L)).thenReturn(new PerfilPublicoResponse(12L, "Donante Numero12", "Colaborador",
                18, List.of(), LocalDateTime.of(2026, 3, 10, 12, 0), 2, 10.0, 12));

        mvc.perform(get("/admin/rankings").param("periodo", "2026-09").param("pagina", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("href=\"/admin/rankings?periodo=2026-09&amp;pagina=2&amp;perfil=12\""),
                        not(containsString("id=\"modal-perfil-publico\"")))));

        mvc.perform(get("/admin/rankings").param("periodo", "2026-09").param("pagina", "2").param("perfil", "12"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"modal-perfil-publico\""),
                        containsString("data-cerrar-a=\"/admin/rankings?periodo=2026-09&amp;pagina=2\""),
                        containsString("Mejor puesto: 12°"))));
    }

    @Test
    void conElPerfilAbiertoElPaginadorNoLoArrastra() throws Exception {
        when(incentivosApi.perfilPublico(12L)).thenReturn(new PerfilPublicoResponse(12L, "Donante Numero12", "Colaborador",
                18, List.of(), LocalDateTime.of(2026, 3, 10, 12, 0), 2, 10.0, 12));

        mvc.perform(get("/admin/rankings?periodo=2026-09&pagina=2&perfil=12"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("pagina=3"),
                        not(containsString("perfil=12&amp;pagina=")),
                        not(containsString("&amp;perfil=12\" aria-label")))));
    }

    @Test
    void unDonanteSinPerfilPublicoMuestraNoDisponible() throws Exception {
        when(incentivosApi.perfilPublico(77L)).thenThrow(new RecursoNoEncontradoException("No encontramos lo que buscabas"));

        mvc.perform(get("/admin/rankings").param("perfil", "77"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Este perfil no está disponible."),
                        containsString("data-cerrar-a=\"/admin/rankings\""))));
    }
}
