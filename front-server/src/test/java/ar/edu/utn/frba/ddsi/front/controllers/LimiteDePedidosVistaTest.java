package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.config.LimiteDePedidosFilter;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// La pantalla del 429 se renderiza de verdad. Misma configuración que las otras pruebas de
// vistas, para que compartan el contexto.
@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class LimiteDePedidosVistaTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

    @Test
    void quienSePasoDelLimiteVeCuantoTieneQueEsperarConUn429() throws Exception {
        mvc.perform(post(LimiteDePedidosFilter.VISTA).requestAttr(LimiteDePedidosFilter.SEGUNDOS, 12L))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().string(containsString("Hiciste muchos intentos seguidos")))
                .andExpect(content().string(containsString("Probá de nuevo en 12 segundos")));
    }

    @Test
    void entrarAMandoALaPantallaLlevaAlInicio() throws Exception {
        mvc.perform(get(LimiteDePedidosFilter.VISTA))
                .andExpect(redirectedUrl("/"));
    }
}
