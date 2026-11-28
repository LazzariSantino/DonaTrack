package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class CaidaDeUnServicioTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

    @BeforeEach
    void entrarComoDonante() {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("ana", null, "ROLE_DONANTE"));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void siUnFormularioFallaPorUnServicioCaidoSeVuelveALaPaginaConUnAviso() throws Exception {
        when(notificacionesApi.notificacion(anyLong()))
                .thenThrow(new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", null));

        mvc.perform(post("/notificaciones/7/leida")
                        .header("Accept", "text/html,application/xhtml+xml")
                        .header("Referer", "http://localhost/notificaciones?pagina=2"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/notificaciones?pagina=2"))
                .andExpect(flash().attribute("mensaje", Avisos.NO_DISPONIBLE))
                .andExpect(flash().attribute("tipoMensaje", Avisos.Tipo.NO_DISPONIBLE));
    }

    @Test
    void siElPedidoEsUnFetchSigueRespondiendo503() throws Exception {
        when(notificacionesApi.notificacion(anyLong()))
                .thenThrow(new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", null));

        mvc.perform(post("/notificaciones/7/leida")
                        .header("Accept", "*/*")
                        .header("Referer", "http://localhost/notificaciones"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void noRedirigeAOtroSitio() throws Exception {
        when(notificacionesApi.notificacion(anyLong()))
                .thenThrow(new ServicioNoDisponibleException("No pudimos comunicarnos con el servicio", null));

        mvc.perform(post("/notificaciones/7/leida")
                        .header("Accept", "text/html")
                        .header("Referer", "https://otro-sitio.example/robar"))
                .andExpect(status().isServiceUnavailable());
    }
}
