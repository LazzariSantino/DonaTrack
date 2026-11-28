package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.FotoEntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.FotosService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.TarjetaDeDonacion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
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
class PortadaDelAdminTest {

    private static final String FOTO = "/subidas/entregas/e1/caja.jpg";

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

    private final EntregaResponse entrega = new EntregaResponse("e1", 9L, null, "ENTREGADA", null, List.of(7L), null,
            List.of(new FotoEntregaResponse(FOTO, LocalDateTime.now())), "token", LocalDateTime.now().minusDays(2));

    @BeforeEach
    void entrarComoAdmin() {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
        when(sesionService.rolActivo(any())).thenReturn("ADMIN");
        when(donacionesApi.donacion(7L)).thenReturn(new DonacionResponse(7L, 1L, "Ana", 3L, "Camperas", "Ropa", null,
                List.of(new BienDonadoResponse(5.0, "UNIDADES", "Campera de abrigo", null)), null, null,
                "ENTREGADA", LocalDateTime.now().minusDays(5), LocalDateTime.now().minusDays(2), 9L, "Comedor Los Peques"));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void muestraLasDestacadasYLasEntregasConFotoParaDestacar() throws Exception {
        when(donacionesApi.destacados()).thenReturn(List.of(new DestacadoResponse(1L, 4L, "Frazadas",
                "Se entregaron 10 unidades al Hogar San José.", "Almagro", "/subidas/portada/f.jpg",
                LocalDateTime.now().minusDays(3), LocalDateTime.now())));
        when(logisticaApi.entregas()).thenReturn(List.of(entrega));

        mvc.perform(get("/admin/portada"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Frazadas"),
                        containsString("En la portada"),
                        containsString("Camperas"),
                        containsString("value=\"" + FOTO + "\""))));
    }

    @Test
    void lasCandidatasSePaginanYSoloSePideElDetalleDeLasQueSeVen() throws Exception {
        when(donacionesApi.destacados()).thenReturn(List.of());
        List<Long> ids = java.util.stream.LongStream.rangeClosed(1, 10).boxed().toList();
        when(logisticaApi.entregas()).thenReturn(List.of(new EntregaResponse("e1", 9L, null, "ENTREGADA", null, ids,
                null, List.of(new FotoEntregaResponse(FOTO, LocalDateTime.now())), "token",
                LocalDateTime.now().minusDays(2))));
        ids.forEach(id -> when(donacionesApi.donacion(id)).thenReturn(new DonacionResponse(id, 1L, "Ana", 3L,
                "Camperas " + id, "Ropa", null, List.of(new BienDonadoResponse(5.0, "UNIDADES", "Campera", null)),
                null, null, "ENTREGADA", LocalDateTime.now().minusDays(5), LocalDateTime.now().minusDays(2), 9L,
                "Comedor Los Peques")));

        mvc.perform(get("/admin/portada").param("pagina", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Camperas 9"),
                        containsString("Camperas 10"),
                        containsString("9–10 de 10"),
                        containsString("#candidatas"))));

        verify(donacionesApi).donacion(9L);
        verify(donacionesApi, never()).donacion(1L);
    }

    @Test
    void alDestacarCopiaLaFotoYGuardaLaTarjeta() throws Exception {
        when(logisticaApi.entregaDeLaDonacion(7L)).thenReturn(entrega);
        doReturn("/subidas/portada/copia.jpg").when(fotosService).copiar(FOTO, "portada");

        mvc.perform(post("/admin/portada/destacar").param("donacionId", "7").param("foto", FOTO))
                .andExpect(redirectedUrl("/admin/portada"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.OK));

        verify(donacionesApi).destacar(eq(7L), any(TarjetaDeDonacion.class), eq("/subidas/portada/copia.jpg"));
    }

    @Test
    void noDestacaUnaFotoQueNoEsDeEsaEntrega() throws Exception {
        when(logisticaApi.entregaDeLaDonacion(7L)).thenReturn(entrega);

        mvc.perform(post("/admin/portada/destacar").param("donacionId", "7").param("foto", "/subidas/otra/foto.jpg"))
                .andExpect(redirectedUrl("/admin/portada"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.ERROR));

        verify(fotosService, never()).copiar(anyString(), anyString());
        verify(donacionesApi, never()).destacar(any(), any(), any());
    }
}
