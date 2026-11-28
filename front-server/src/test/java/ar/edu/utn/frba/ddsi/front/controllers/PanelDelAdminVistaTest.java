package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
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

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class PanelDelAdminVistaTest {

    private static final String FOTO = "/subidas/bienes/silla.png";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;
    @MockitoBean
    private IncentivosApiService incentivosApi;

    @BeforeEach
    void comoAdmin() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
        when(sesionService.rolActivo(any())).thenReturn("ADMIN");
        when(sesionService.perfilActivo(any())).thenReturn(Optional.of(PerfilDeSesion.de("ADMIN", null, "admin", null)));
        when(donacionesApi.donaciones(any())).thenReturn(Pagina.vacia(20));
        when(donacionesApi.resumen()).thenReturn(ResumenDeDonaciones.VACIO);
        when(donacionesApi.categorias()).thenReturn(List.of());
        when(donacionesApi.entidadesSinUbicar(anyInt())).thenReturn(Pagina.vacia(30));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void elMatchmakingSeEjecutaDesdeLaPaginaYNoDesdeElModalDeAsignacion() throws Exception {
        mvc.perform(get("/admin/asignaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("action=\"/admin/asignaciones/matchmaking\""),
                        containsString("Volver a ejecutar el matchmaking"),
                        not(containsString("recalcular=true")))));
    }

    @Test
    void ejecutarElMatchmakingLoLanzaEnSegundoPlanoYAvisa() throws Exception {
        when(donacionesApi.calcularRankings()).thenReturn(true);

        mvc.perform(post("/admin/asignaciones/matchmaking"))
                .andExpect(redirectedUrl("/admin/asignaciones"))
                .andExpect(flash().attribute("mensaje", containsString("empezó a correr en segundo plano")));

        verify(donacionesApi).calcularRankings();
    }

    @Test
    void alLanzarloLaPaginaQuedaEsperandoQueTermineParaActualizarseSola() throws Exception {
        when(donacionesApi.calcularRankings()).thenReturn(true);

        mvc.perform(post("/admin/asignaciones/matchmaking"))
                .andExpect(flash().attribute("calculando", true))
                .andExpect(flash().attribute("mensaje", containsString("se actualiza sola")));

        mvc.perform(get("/admin/asignaciones").flashAttr("calculando", true))
                .andExpect(content().string(allOf(
                        containsString("id=\"aviso-calculando\""),
                        containsString("data-estado=\"/admin/asignaciones/matchmaking/estado\""))));
    }

    @Test
    void elEstadoDelMatchmakingSeConsultaComoJson() throws Exception {
        when(donacionesApi.matchmakingEnCurso()).thenReturn(true);

        mvc.perform(get("/admin/asignaciones/matchmaking/estado"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"enCurso\":true}"));
    }

    @Test
    void siNoSePuedeConsultarElEstadoSeLoDaPorTerminado() throws Exception {
        doThrow(new ServicioNoDisponibleException("donaciones", null)).when(donacionesApi).matchmakingEnCurso();

        mvc.perform(get("/admin/asignaciones/matchmaking/estado"))
                .andExpect(content().json("{\"enCurso\":false}"));
    }

    @Test
    void siYaHayUnMatchmakingEnCursoSeAvisaQueHayQueEsperarlo() throws Exception {
        when(donacionesApi.calcularRankings()).thenReturn(false);

        mvc.perform(post("/admin/asignaciones/matchmaking"))
                .andExpect(redirectedUrl("/admin/asignaciones"))
                .andExpect(flash().attribute("mensaje", containsString("Ya hay un matchmaking en curso")));
    }

    @Test
    void siElMatchmakingFallaSeAvisaSinCortarLaPagina() throws Exception {
        doThrow(new ServicioNoDisponibleException("donaciones", null)).when(donacionesApi).calcularRankings();

        mvc.perform(post("/admin/asignaciones/matchmaking"))
                .andExpect(redirectedUrl("/admin/asignaciones"))
                .andExpect(flash().attribute("mensaje", containsString("No pudimos lanzar el matchmaking")));
    }

    @Test
    void enElInventarioLaFotoVaEnLugarDelIconoYElDetalleSeArmaParaElModal() throws Exception {
        DonacionResponse silla = new DonacionResponse(8L, 3L, "Ana Gómez", 7L, "Sillas", "Muebles", null,
                List.of(new BienDonadoResponse(4.0, "UNIDADES", "Sillas de madera", FOTO),
                        new BienDonadoResponse(1.0, "UNIDADES", "Mesa", null)),
                null, "USADO", "EN_DEPOSITO", LocalDateTime.of(2026, 11, 20, 10, 30), null, null, null);
        when(donacionesApi.inventario(any(), anyInt(), anyInt())).thenReturn(Pagina.de(List.of(silla), 0, 20, 1));

        mvc.perform(get("/admin/inventario"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<img class=\"bi bi-foto\" src=\"" + FOTO + "\""),
                        containsString("data-detalle=\"detalle-8\""),
                        containsString("<template id=\"detalle-8\" data-titulo=\"Donación DON-8\">"),
                        containsString("<b>Usado</b>"),
                        containsString("alt=\"Foto de Sillas de madera\""),
                        containsString("<b>4 unidades de Sillas de madera</b>"),
                        containsString("Sin foto"),
                        containsString("id=\"modal-donacion\""))));
    }

    @Test
    void elAdminGeneraElRankingDelMesADemanda() throws Exception {
        mvc.perform(post("/admin/rankings/generar").param("periodo", "2026-11"))
                .andExpect(redirectedUrl("/admin/rankings"))
                .andExpect(flash().attribute("mensaje", containsString("Generamos el ranking de noviembre 2026")));

        verify(incentivosApi).generarRanking("2026-11");
    }

    @Test
    void elAdminEvaluaLasRachasADemanda() throws Exception {
        when(incentivosApi.evaluarRachas()).thenReturn(2);

        mvc.perform(post("/admin/rankings/rachas"))
                .andExpect(redirectedUrl("/admin/rankings"))
                .andExpect(flash().attribute("mensaje", containsString("2 donantes perdieron")));
    }
}
