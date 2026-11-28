package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.logistica.EstadoDelPlanificador;
import ar.edu.utn.frba.ddsi.front.dto.logistica.RutaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.SolicitudPlanificacionResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class RutasDelAdminVistaTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private LogisticaApiService logisticaApi;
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
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private static SolicitudPlanificacionResponse pendiente() {
        return new SolicitudPlanificacionResponse("req-1", LocalDateTime.now(), "PENDIENTE", null,
                LocalDate.now().plusDays(1), List.of());
    }

    @Test
    void conElMockSeVeElPuntoAzulDelPlanificadorSimulado() throws Exception {
        when(logisticaApi.estadoDelPlanificador()).thenReturn(new EstadoDelPlanificador("MOCK", true));

        mvc.perform(get("/admin/rutas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("punto-estado punto-mock"),
                        containsString("Planificador simulado (mock)"))));
    }

    @Test
    void conElExternoCaidoSeVeElPuntoRojo() throws Exception {
        when(logisticaApi.estadoDelPlanificador()).thenReturn(new EstadoDelPlanificador("EXTERNO", false));

        mvc.perform(get("/admin/rutas"))
                .andExpect(content().string(allOf(
                        containsString("punto-estado punto-caido"),
                        containsString("Planificador externo: no responde"))));
    }

    @Test
    void siLogisticaNoContestaElPlanificadorFiguraSinDatos() throws Exception {
        doThrow(new ServicioNoDisponibleException("logistica", null)).when(logisticaApi).estadoDelPlanificador();

        mvc.perform(get("/admin/rutas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("punto-estado punto-caido")));
    }

    @Test
    void conUnaSolicitudPendienteLaPaginaEsperaLaRespuestaYSeActualizaSola() throws Exception {
        when(logisticaApi.solicitudesDePlanificacion()).thenReturn(List.of(pendiente()));

        mvc.perform(get("/admin/rutas"))
                .andExpect(content().string(allOf(
                        containsString("id=\"espera-planificacion\""),
                        containsString("data-estado=\"/admin/rutas/planificacion/estado\""),
                        not(containsString("Actualizá la página en unos seg")))));
    }

    private static RutaResponse ruta(String id, String estado, LocalDate fecha) {
        return new RutaResponse(id, "cam-" + id, fecha, estado, List.of(), List.of(), List.of());
    }

    @Test
    void arribaVanLasActivasYAbajoLasCompletadasPaginadasDeLaMasNueva() throws Exception {
        LocalDate hoy = LocalDate.now();
        List<RutaResponse> rutas = new java.util.ArrayList<>(List.of(
                ruta("activa", "EN_CURSO", hoy), ruta("vieja", "PLANIFICADA", hoy.minusDays(2))));
        for (int i = 1; i <= 12; i++) {
            rutas.add(ruta("c" + i, "COMPLETADA", hoy.minusDays(i)));
        }
        when(logisticaApi.rutas()).thenReturn(rutas);

        String html = mvc.perform(get("/admin/rutas")).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(2, html.split("<article class=\"ruta\"", -1).length - 1);
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("De un día anterior"));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("id=\"rutas-completadas\""));
        org.junit.jupiter.api.Assertions.assertEquals(5, html.split("class=\"fila-completada\"", -1).length - 1);

        String tercera = mvc.perform(get("/admin/rutas").param("pagina", "3")).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(2, tercera.split("class=\"fila-completada\"", -1).length - 1);

        String deUnDia = mvc.perform(get("/admin/rutas").param("dia", hoy.minusDays(3).toString()))
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(1, deUnDia.split("class=\"fila-completada\"", -1).length - 1);
        org.junit.jupiter.api.Assertions.assertTrue(deUnDia.contains("value=\"" + hoy.minusDays(3) + "\""));

        String vacio = mvc.perform(get("/admin/rutas").param("dia", hoy.plusDays(30).toString()))
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(vacio.contains("No hay rutas completadas ese día"));
    }

    @Test
    void cadaParadaDiceQueDonacionesLleva() throws Exception {
        var entrega = new ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse("ent-1", 5L, "cam-1", "PENDIENTE", null,
                List.of(7L), null, List.of(), null, null);
        var destino = new ar.edu.utn.frba.ddsi.front.dto.logistica.DestinoResponse(null, entrega);
        when(logisticaApi.rutas()).thenReturn(List.of(new RutaResponse("r1", "cam-1", LocalDate.now(), "PLANIFICADA",
                List.of(destino), List.of(), List.of())));
        var donacion = org.mockito.Mockito.mock(ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse.class);
        when(donacion.donacionId()).thenReturn(7L);
        when(donacion.bienes()).thenReturn(List.of(
                new ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse(10.0, "UNIDADES", "Frazada de dos plazas", null)));
        when(donacionesApi.donacionesDe(List.of(7L))).thenReturn(List.of(donacion));

        mvc.perform(get("/admin/rutas"))
                .andExpect(content().string(containsString("10 unidades de Frazada de dos plazas")));
    }

    @Test
    void elEstadoDeLaPlanificacionSeConsultaComoJson() throws Exception {
        when(logisticaApi.solicitudesDePlanificacion()).thenReturn(List.of(pendiente()));

        mvc.perform(get("/admin/rutas/planificacion/estado"))
                .andExpect(content().json("{\"enCurso\":true}"));
    }
}
