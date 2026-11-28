package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.ConteoDeNotificaciones;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class BandejaPaginadaVistaTest {

    private static final long DONANTE = 7L;

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

    @BeforeEach
    void comoDonante() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("ana", null, "ROLE_DONANTE"));
        when(sesionService.rolActivo(any())).thenReturn("DONANTE");
        when(sesionService.personaIdActiva(any())).thenReturn(DONANTE);
        when(sesionService.perfilActivo(any())).thenReturn(Optional.of(PerfilDeSesion.de("DONANTE", DONANTE, "Ana", null)));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private static List<NotificacionResponse> leidas(long desde, long hasta) {
        return LongStream.rangeClosed(desde, hasta)
                .mapToObj(id -> new NotificacionResponse(id, "EMAIL", "ana@mail.com", "Aviso " + id, "DONACION_ASIGNADA",
                        DONANTE, "DONANTE", true, LocalDateTime.now().minusDays(id), null, List.of()))
                .toList();
    }

    private void conLaPagina(int indice, List<NotificacionResponse> contenido, long total, long sinLeer) {
        when(notificacionesApi.de(eq("DONANTE"), eq(DONANTE), any(), eq(indice)))
                .thenReturn(Pagina.de(contenido, indice, NotificacionesApiService.POR_PAGINA, total));
        when(notificacionesApi.conteoDe("DONANTE", DONANTE))
                .thenReturn(new ConteoDeNotificaciones(total, sinLeer, Map.of("DONACION_ASIGNADA", total)));
    }

    @Test
    void laBandejaMuestraArribaElRangoComoGmail() throws Exception {
        conLaPagina(0, leidas(1, 10), 37, 0);

        mvc.perform(get("/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<span class=\"pag-info\">1–10 de 37</span>"),
                        containsString("aria-label=\"Más antiguas\""),
                        not(containsString("aria-label=\"Más recientes\"")))));
    }

    @Test
    void enLaUltimaPaginaElRangoTerminaEnElTotal() throws Exception {
        conLaPagina(3, leidas(31, 37), 37, 0);

        mvc.perform(get("/notificaciones").param("pagina", "4"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("31–37 de 37"),
                        containsString("aria-label=\"Más recientes\""),
                        not(containsString("aria-label=\"Más antiguas\"")))));
    }

    @Test
    void lasSinLeerSeCuentanEnTodaLaBandejaYNoSoloEnLaPagina() throws Exception {
        conLaPagina(0, leidas(1, 10), 37, 4);

        mvc.perform(get("/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("data-sin-leer=\"4\">4 sin leer</p>"),
                        not(containsString("id=\"marcar-leidas\" disabled")))));
    }
}
