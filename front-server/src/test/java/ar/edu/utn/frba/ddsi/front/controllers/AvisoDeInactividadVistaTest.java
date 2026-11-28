package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donante.AvisoDeInactividadResponse;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.ConteoDeNotificaciones;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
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

import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// El admin dispara a mano el control de inactividad desde Notificaciones. Misma configuración
// que las otras pruebas de vistas, para que compartan el contexto.
@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class AvisoDeInactividadVistaTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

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

    @Test
    void laPaginaDeNotificacionesTieneElBotonParaAvisarALosInactivos() throws Exception {
        when(notificacionesApi.conteoDe(anyString(), anyLong())).thenReturn(ConteoDeNotificaciones.VACIO);
        when(notificacionesApi.conteoDeTodas()).thenReturn(ConteoDeNotificaciones.VACIO);
        when(notificacionesApi.de(anyString(), anyLong(), any(), anyInt())).thenReturn(Pagina.vacia(20));

        mvc.perform(get("/admin/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Avisar a los donantes inactivos")));
    }

    @Test
    void alDispararloSeVeACuantosDonantesSeLesAviso() throws Exception {
        when(donacionesApi.avisarDonantesInactivos()).thenReturn(new AvisoDeInactividadResponse(3));

        mvc.perform(post("/admin/notificaciones/inactividad"))
                .andExpect(redirectedUrl("/admin/notificaciones"))
                .andExpect(flash().attribute("mensaje",
                        "Se les avisó a 3 donantes que llevan más de 20 días sin donar."));
    }

    @Test
    void elMensajeDiceSiNoHabiaANadieQueAvisar() {
        assertEquals("No hay donantes inactivos a los que todavía no se les haya avisado.",
                new AvisoDeInactividadResponse(0).mensaje());
        assertEquals("Se le avisó a 1 donante que lleva más de 20 días sin donar.",
                new AvisoDeInactividadResponse(1).mensaje());
    }
}
