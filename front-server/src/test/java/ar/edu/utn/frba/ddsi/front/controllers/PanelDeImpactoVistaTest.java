package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MetricaAcumuladaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MetricaResponse;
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

import java.util.List;
import java.util.Map;
import java.util.Optional;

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
class PanelDeImpactoVistaTest {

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
    void comoDonante() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("ana", null, "ROLE_DONANTE"));
        when(sesionService.rolActivo(any())).thenReturn("DONANTE");
        when(sesionService.personaIdActiva(any())).thenReturn(5L);
        when(sesionService.perfilActivo(any())).thenReturn(Optional.of(PerfilDeSesion.de("DONANTE", 5L, "Ana Díaz", "ana@example.com")));
        when(donacionesApi.donante(5L)).thenReturn(new DonanteResponse(5L, "ana@example.com", null, List.of()));
        when(donacionesApi.resumenDe(5L)).thenReturn(new ResumenDeDonaciones(12, Map.of("ENTREGADA", 7L, "EN_TRASLADO", 2L),
                Map.of(), Map.of(), 0, 4, 0, 0, 340, Map.of(), 9));
        when(donacionesApi.donacionesDe(any(), any())).thenReturn(Pagina.vacia(3));
        when(incentivosApi.historico(any(), any(Integer.class))).thenReturn(List.of());
        when(incentivosApi.metricas(5L)).thenReturn(new MetricaResponse("2026-11", 0, 0, 1, 0, 1, 1, 10,
                new MetricaAcumuladaResponse(12, 3, 3, 5, 340), null));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void lasOrganizacionesAsistidasSonLasQueRecibieronAlgunaDonacion() throws Exception {
        mvc.perform(get("/panel"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<b>3</b><span>organizaciones asistidas</span>")));
    }

    @Test
    void sinElServicioDeIncentivosLasOrganizacionesAsistidasQuedanEnBlanco() throws Exception {
        when(incentivosApi.metricas(5L)).thenThrow(new RuntimeException("caído"));

        mvc.perform(get("/panel"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<h2>Mi impacto</h2>"),
                        containsString("<b>—</b><span>organizaciones asistidas</span>"))));
    }

    @Test
    void elPanelMuestraElImpactoConSusCifrasYElGrafico() throws Exception {
        mvc.perform(get("/panel"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<h2>Mi impacto</h2>"),
                        containsString("<b>9</b><span>donaciones realizadas</span>"),
                        containsString("<b>340</b><span>bienes aportados</span>"),
                        containsString("2 en camino ahora"),
                        containsString("<b>7</b><span>entregas confirmadas</span>"),
                        containsString("id=\"grafico\""))));
    }

    @Test
    void elPerfilYaNoRepiteElImpacto() throws Exception {
        mvc.perform(get("/perfil"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<h2>Mi impacto</h2>"))));
    }
}
