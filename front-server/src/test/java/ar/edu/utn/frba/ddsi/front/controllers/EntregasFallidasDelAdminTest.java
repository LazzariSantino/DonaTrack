package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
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
import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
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
class EntregasFallidasDelAdminTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private LogisticaApiService logisticaApi;
    @MockitoBean
    private SesionService sesionService;

    private final EntregaResponse fallida = new EntregaResponse("e1", 9L, "c1", "NO_RECIBIDA",
            "La entidad estaba cerrada", List.of(7L, 8L), null, List.of(), "token", LocalDateTime.now().minusHours(3));

    @BeforeEach
    void entrarComoAdmin() {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
        when(sesionService.rolActivo(any())).thenReturn("ADMIN");
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listaLasEntregasSinRecibirConSuMotivoYLasDosSalidas() throws Exception {
        when(logisticaApi.entregasNoRecibidas()).thenReturn(List.of(fallida));
        when(donacionesApi.entidadesPorId(any())).thenReturn(Map.of(9L, new EntidadResponse(9L, "COMEDOR_COMUNITARIO",
                "Comedor Los Peques", "Mitre", 100, null, null, "Barracas", "CABA", "1000", "peques@example.com",
                List.of(), null, null, "EMAIL")));

        mvc.perform(get("/admin/entregas-fallidas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Comedor Los Peques"),
                        containsString("DON-7, DON-8"),
                        containsString("La entidad estaba cerrada"),
                        containsString("/admin/entregas/e1/volver-a-deposito"),
                        containsString("/admin/entregas/e1/reprogramar"))));
    }

    @Test
    void sinCasosPorRevisarLoDice() throws Exception {
        when(logisticaApi.entregasNoRecibidas()).thenReturn(List.of());

        mvc.perform(get("/admin/entregas-fallidas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No hay entregas fallidas para revisar")));
    }

    @Test
    void volverADepositoPasaPorLogistica() throws Exception {
        mvc.perform(post("/admin/entregas/e1/volver-a-deposito"))
                .andExpect(redirectedUrl("/admin/entregas-fallidas"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.OK));

        verify(logisticaApi).devolverADeposito("e1");
    }

    @Test
    void reprogramarPasaPorLogistica() throws Exception {
        mvc.perform(post("/admin/entregas/e1/reprogramar"))
                .andExpect(redirectedUrl("/admin/entregas-fallidas"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.OK));

        verify(logisticaApi).reprogramar("e1");
    }

    @Test
    void siLogisticaLaRechazaMuestraSuMotivo() throws Exception {
        doThrow(new RechazoDelServicioException("Solo se puede reprogramar una entrega NO_RECIBIDA", null))
                .when(logisticaApi).reprogramar("e1");

        mvc.perform(post("/admin/entregas/e1/reprogramar"))
                .andExpect(redirectedUrl("/admin/entregas-fallidas"))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.ERROR))
                .andExpect(flash().attribute("mensaje", "Solo se puede reprogramar una entrega NO_RECIBIDA"));
    }
}
