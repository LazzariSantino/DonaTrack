package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.FotosService;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class ConfirmacionDeRecepcionTest {

    private static final String ENTREGA = "6650f1c2a9b3e41d2c7f0a11";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private LogisticaApiService logisticaApi;
    @MockitoSpyBean
    private FotosService fotosService;
    @MockitoBean
    private SesionService sesionService;

    @BeforeEach
    void entrarComoEntidad() {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("comedor", null, "ROLE_ENTIDAD"));
        when(sesionService.rolActivo(any())).thenReturn("ENTIDAD");
        when(sesionService.personaIdActiva(any())).thenReturn(3L);
        when(sesionService.perfilActivo(any())).thenReturn(
                Optional.of(PerfilDeSesion.de("ENTIDAD", 3L, "Comedor Los Peques", "comedor@gmail.com")));
        when(logisticaApi.entregasDe(3L)).thenReturn(List.of(new EntregaResponse(ENTREGA, 3L, "c1", "EN_TRASLADO",
                null, List.of(10L), null, List.of(), "token", null)));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sinFotoNoSeConfirmaLaRecepcion() throws Exception {
        MockMultipartFile vacia = new MockMultipartFile("fotos", "", "application/octet-stream", new byte[0]);

        mvc.perform(multipart("/entidad/entregas/{id}/confirmar", ENTREGA).file(vacia))
                .andExpect(redirectedUrl("/entidad/seguimiento"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.ERROR));

        verify(logisticaApi, never()).confirmar(anyString(), anyList());
        verify(fotosService, never()).guardarTodas(anyList(), anyString(), anyInt());
    }

    @Test
    void lasFotosViajanEnLaMismaConfirmacion() throws Exception {
        MockMultipartFile foto = new MockMultipartFile("fotos", "caja.jpg", "image/jpeg", new byte[]{1, 2, 3});
        List<String> urls = List.of("/subidas/entregas/" + ENTREGA + "/caja.jpg");
        doReturn(urls).when(fotosService).guardarTodas(anyList(), eq("entregas/" + ENTREGA), anyInt());

        mvc.perform(multipart("/entidad/entregas/{id}/confirmar", ENTREGA).file(foto))
                .andExpect(redirectedUrl("/entidad/seguimiento"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.OK));

        verify(logisticaApi).confirmar(ENTREGA, urls);
    }

    @Test
    void laNoRecepcionTambienVuelveAlSeguimiento() throws Exception {
        mvc.perform(post("/entidad/entregas/{id}/no-recibida", ENTREGA).param("motivo", "No vino nadie"))
                .andExpect(redirectedUrl("/entidad/seguimiento"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.OK));

        verify(logisticaApi).marcarNoRecibida(ENTREGA, Map.of("motivo", "No vino nadie"));
    }

    @Test
    void cadaEntregaEnCaminoSeConfirmaDesdeElSeguimiento() throws Exception {
        when(logisticaApi.camionesDe(anyList())).thenReturn(Map.of());
        when(donacionesApi.donacionesRecibidasPor(eq(3L), any())).thenReturn(Pagina.de(List.of(enTraslado()), 0, 100, 1));

        mvc.perform(get("/entidad/seguimiento"))
                .andExpect(content().string(allOf(
                        containsString("data-entrega=\"" + ENTREGA + "\""),
                        containsString("Confirmar recepción"),
                        containsString("No la recibí"),
                        containsString("id=\"modal-recepcion\""),
                        containsString("Arroz largo fino"))));
    }

    @Test
    void lasDonacionesAsignadasYaNoConfirmanDonacionPorDonacion() throws Exception {
        when(donacionesApi.donacionesRecibidasPor(eq(3L), any())).thenReturn(Pagina.de(List.of(enTraslado()), 0, 6, 1));
        when(donacionesApi.resumenDeLaEntidad(3L)).thenReturn(ResumenDeDonaciones.VACIO);
        when(donacionesApi.historialDe(anyLong())).thenReturn(List.of());

        mvc.perform(get("/entidad/donaciones"))
                .andExpect(content().string(allOf(
                        containsString("DON-10"),
                        containsString("Ver detalle"),
                        not(containsString("abrir-recepcion")),
                        not(containsString("modal-recepcion")))));
    }

    @Test
    void siLogisticaEstaCaidaLaAccionMuestraElAvisoDeNoDisponibleConReintentar() throws Exception {
        doAnswer(pedido -> {
            throw new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", null);
        }).when(logisticaApi).marcarNoRecibida(anyString(), any());

        mvc.perform(post("/entidad/entregas/{id}/no-recibida", ENTREGA))
                .andExpect(redirectedUrl("/entidad/seguimiento"))
                .andExpect(flash().attribute("mensaje", Avisos.NO_DISPONIBLE))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.NO_DISPONIBLE));
    }

    @Test
    void siUnaPaginaNoCargaPorUnServicioCaidoOfreceReintentar() throws Exception {
        when(donacionesApi.necesidadesDe(eq(3L), any(), anyList(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", null));

        mvc.perform(get("/entidad/necesidades"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(allOf(
                        containsString("Esta sección no está disponible en este momento"),
                        containsString("data-reintentar"),
                        not(containsString("No pudimos comunicarnos")))));
    }

    @Test
    void elMenuLateralMuestraCuantasNotificacionesFaltanLeer() throws Exception {
        when(logisticaApi.camionesDe(anyList())).thenReturn(Map.of());
        when(donacionesApi.donacionesRecibidasPor(eq(3L), any())).thenReturn(Pagina.de(List.of(enTraslado()), 0, 100, 1));
        when(notificacionesApi.tieneBandeja("ENTIDAD")).thenReturn(true);
        when(notificacionesApi.personaDeLaBandeja("ENTIDAD", 3L)).thenReturn(3L);
        when(notificacionesApi.resumenDe(eq("ENTIDAD"), eq(3L), anyInt()))
                .thenReturn(new ResumenNotificacionesResponse(4, List.of()));

        mvc.perform(get("/entidad/seguimiento"))
                .andExpect(content().string(allOf(
                        containsString("class=\"side-punto\" aria-hidden=\"true\" data-sin-leer=\"4\"></span>"),
                        containsString("(4 sin leer)"))));
    }

    private static DonacionResponse enTraslado() {
        return new DonacionResponse(10L, 5L, "Ana Díaz", 1L, "Arroz", "Alimentos", null,
                List.of(new BienDonadoResponse(10.0, "KG", "Arroz largo fino", null)),
                null, null, "EN_TRASLADO", LocalDateTime.now(), LocalDateTime.now(), 3L, "Comedor Los Peques");
    }
}
