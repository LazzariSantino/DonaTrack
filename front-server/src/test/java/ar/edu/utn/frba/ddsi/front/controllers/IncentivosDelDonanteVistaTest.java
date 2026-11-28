package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.incentivo.InsigniaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MisionEnCursoResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MisionResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MisionResumenResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.ProgresoCategoriaResponse;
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

import java.time.LocalDateTime;
import java.util.List;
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
class IncentivosDelDonanteVistaTest {

    private static final InsigniaResponse NOVATO = new InsigniaResponse(1L, "Novato", "Primera donación", null, true,
            LocalDateTime.of(2026, 3, 10, 12, 0));
    private static final InsigniaResponse DESTINO = new InsigniaResponse(2L, "Destino", "Primera entrega", null, false, null);
    private static final InsigniaResponse CONSTANCIA = new InsigniaResponse(3L, "Constancia", "Tres meses seguidos", null, false, null);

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
        when(incentivosApi.insignias(5L)).thenReturn(List.of(NOVATO));
        when(incentivosApi.progreso(5L)).thenReturn(new ProgresoCategoriaResponse("Colaborador", "Sostenedor", 3,
                List.of(new MisionResponse(10L, "Primera Donación", "Registrá tu primera donación", 1, NOVATO,
                        LocalDateTime.of(2026, 3, 10, 12, 0))),
                new MisionEnCursoResponse(11L, "Primera Entrega", "Que una donación tuya llegue a destino", 2, 1, DESTINO),
                List.of(new MisionResumenResponse(12L, "Racha", "Doná tres meses seguidos", 3, CONSTANCIA))));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void muestraLaCategoriaYCuantasMisionesCompleto() throws Exception {
        mvc.perform(get("/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<b>Colaborador</b>"),
                        containsString("width:33%"),
                        containsString("<b>1 de 3</b>"),
                        containsString("Al terminarlas pasás a <b>Sostenedor</b>"))));
    }

    @Test
    void separaLasMisionesCumplidasLaEnCursoYLasBloqueadas() throws Exception {
        mvc.perform(get("/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<b>Primera Donación</b>"),
                        containsString("<span>1 de 1</span>"),
                        containsString("<b>Primera Entrega</b>"),
                        containsString("width:50%"),
                        containsString("<span>1 de 2</span>"),
                        containsString("+Insignia Destino"),
                        containsString("<b>Racha</b>"),
                        containsString("Se desbloquea al completar la misión anterior."),
                        containsString("<span>0 de 3</span>"))));
    }

    @Test
    void listaLasInsigniasObtenidasYLasQueFaltan() throws Exception {
        mvc.perform(get("/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("1 de 3 obtenidas"),
                        containsString("<b>Novato</b><span>Desde marzo 2026</span>"),
                        containsString("Visible en el ranking"),
                        containsString("<b>Destino</b><span>Todavía no obtenida</span>"),
                        containsString("<b>Constancia</b><span>Todavía no obtenida</span>"))));
    }

    @Test
    void lasInsigniasConImagenLaMuestranYLasDemasElTilde() throws Exception {
        when(incentivosApi.insignias(5L)).thenReturn(List.of(
                new InsigniaResponse(1L, "Novato", "Primera donación", "/subidas/insignias/novato.png", true,
                        LocalDateTime.of(2026, 3, 10, 12, 0)),
                new InsigniaResponse(4L, "Pilar", null, null, true, LocalDateTime.of(2026, 4, 1, 12, 0))));

        mvc.perform(get("/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("src=\"/subidas/insignias/novato.png\""),
                        containsString("alt=\"Novato\""),
                        containsString("<path d=\"M20 6 L9 17 L4 12\"/></svg></span>\n          <b>Pilar</b>"))));
    }

    @Test
    void porObtenerNoMuestraUnaInsigniaQueYaTiene() throws Exception {
        when(incentivosApi.progreso(5L)).thenReturn(new ProgresoCategoriaResponse("Colaborador", "Sostenedor", 3,
                List.of(),
                new MisionEnCursoResponse(11L, "Primera Entrega", "Que una donación tuya llegue a destino", 2, 1, NOVATO),
                List.of(new MisionResumenResponse(12L, "Racha", "Doná tres meses seguidos", 3, CONSTANCIA))));

        mvc.perform(get("/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<b>Constancia</b><span>Todavía no obtenida</span>"),
                        not(containsString("<b>Novato</b><span>Todavía no obtenida</span>")))));
    }

    @Test
    void sinElServicioDeIncentivosAvisaYNoMuestraMisiones() throws Exception {
        when(incentivosApi.progreso(5L)).thenThrow(new RuntimeException("caído"));
        when(incentivosApi.insignias(5L)).thenThrow(new RuntimeException("caído"));

        mvc.perform(get("/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("el servicio de incentivos no está disponible"),
                        not(containsString("Misiones de mi categoría")))));
    }
}
