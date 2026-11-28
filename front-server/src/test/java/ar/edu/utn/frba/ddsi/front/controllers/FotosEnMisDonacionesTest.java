package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.HistorialEstadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.FotoEntregaResponse;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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
class FotosEnMisDonacionesTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private LogisticaApiService logisticaApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

    @BeforeEach
    void comoDonante() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("ana", null, "ROLE_DONANTE"));
        when(sesionService.rolActivo(any())).thenReturn("DONANTE");
        when(sesionService.personaIdActiva(any())).thenReturn(5L);
        when(sesionService.perfilActivo(any())).thenReturn(Optional.of(PerfilDeSesion.de("DONANTE", 5L, "Ana Díaz", "ana@example.com")));
        when(donacionesApi.resumenDe(5L)).thenReturn(ResumenDeDonaciones.VACIO);
        when(donacionesApi.categorias()).thenReturn(List.of());
        when(donacionesApi.historialDe(anyLong())).thenReturn(List.of());
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unaDonacionEntregadaMuestraLaFotoDelBienYLasDeLaRecepcion() throws Exception {
        this.conDonaciones(donacion(1L, "ENTREGADA", "/subidas/bienes/arroz.jpg"));
        when(logisticaApi.entregaDeLaDonacion(1L)).thenReturn(entregada(
                "/subidas/entregas/r1.jpg", "/subidas/entregas/r2.jpg"));

        mvc.perform(get("/mis-donaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tu foto del bien"),
                        containsString("src=\"/subidas/bienes/arroz.jpg\""),
                        containsString("Así la recibió la entidad"),
                        containsString("src=\"/subidas/entregas/r1.jpg\""),
                        containsString("src=\"/subidas/entregas/r2.jpg\""))));
    }

    @Test
    void elHistorialDiceQuienHizoCadaCambioSinMostrarElUsuario() throws Exception {
        this.conDonaciones(donacion(4L, "VENCIDA", null));
        when(donacionesApi.historialDe(4L)).thenReturn(List.of(
                new HistorialEstadoResponse("EN_DEPOSITO", LocalDateTime.now(), null, null, "SISTEMA"),
                new HistorialEstadoResponse("VENCIDA", LocalDateTime.now(), null, "admin.prueba", "ADMIN")));

        mvc.perform(get("/mis-donaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<span>Automático</span>"),
                        containsString("<span>Administración</span>"),
                        not(containsString("admin.prueba")))));
    }

    @Test
    void unaDonacionSinEntregarNoLeConsultaALogistica() throws Exception {
        this.conDonaciones(donacion(2L, "EN_DEPOSITO", null));

        mvc.perform(get("/mis-donaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("fotos-de-la-donacion"))));
        verify(logisticaApi, never()).entregaDeLaDonacion(anyLong());
    }

    @Test
    void siLogisticaNoRespondeLaPaginaIgualCargaYLoAvisa() throws Exception {
        this.conDonaciones(donacion(3L, "ENTREGADA", null));
        when(logisticaApi.entregaDeLaDonacion(3L)).thenThrow(new IllegalStateException("caído"));

        mvc.perform(get("/mis-donaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No pudimos traer las fotos de la entrega.")));
    }

    private void conDonaciones(DonacionResponse... donaciones) {
        when(donacionesApi.donacionesDe(any(), any())).thenReturn(Pagina.de(List.of(donaciones), 0, 6, donaciones.length));
    }

    private static DonacionResponse donacion(Long id, String estado, String foto) {
        return new DonacionResponse(id, 5L, "Ana Díaz", 1L, "Arroz", "Alimentos", null,
                List.of(new BienDonadoResponse(10.0, "KG", "Arroz largo fino", foto)),
                null, null, estado, LocalDateTime.now(), LocalDateTime.now(), 9L, "Comedor Los Peques");
    }

    private static EntregaResponse entregada(String... fotos) {
        return new EntregaResponse("e1", 9L, "c1", "ENTREGADA", null, List.of(1L), null,
                java.util.Arrays.stream(fotos).map(url -> new FotoEntregaResponse(url, LocalDateTime.now())).toList(),
                "tok", LocalDateTime.now());
    }
}
