package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaForm;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.FotosService;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class AdminInsigniasVistaTest {

    private static final MockMultipartFile SIN_ARCHIVO =
            new MockMultipartFile("imagen", "", "application/octet-stream", new byte[0]);
    private static final MockMultipartFile UNA_IMAGEN =
            new MockMultipartFile("imagen", "serie.png", "image/png", new byte[]{1, 2, 3});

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
    @MockitoSpyBean
    private FotosService fotosService;

    @BeforeEach
    void comoAdminConDosInsignias() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
        when(sesionService.rolActivo(any())).thenReturn("ADMIN");
        when(sesionService.perfilActivo(any())).thenReturn(Optional.of(PerfilDeSesion.de("ADMIN", null, "admin", null)));
        when(incentivosApi.insigniasDelCatalogo()).thenReturn(List.of(
                new InsigniaDelCatalogoResponse(3L, "Serie", "Por diez entregas.", "/subidas/insignias/a.png",
                        11L, "Diez entregas", true, true),
                new InsigniaDelCatalogoResponse(4L, "Pilar", null, null, null, null, false, false)));
        doReturn(Optional.of("/subidas/insignias/n.png")).when(fotosService).guardarUnaJpg(any(), eq("insignias"));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listaLasInsigniasConSuImagenYSuMision() throws Exception {
        mvc.perform(get("/admin/incentivos/insignias"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("src=\"/subidas/insignias/a.png\""),
                        containsString("Diez entregas"),
                        containsString("Sin asignar"),
                        containsString("Sin imagen: no se puede asignar"),
                        containsString("action=\"/admin/incentivos/insignias/4/borrar\""))))
                .andExpect(content().string(not(
                        containsString("action=\"/admin/incentivos/insignias/3/borrar\""))));
    }

    @Test
    void crearUnaInsigniaSubeLaImagenYLaMandaAIncentivos() throws Exception {
        mvc.perform(multipart("/admin/incentivos/insignias").file(UNA_IMAGEN)
                        .param("nombre", "Constancia").param("descripcion", "Por donar seguido."))
                .andExpect(redirectedUrl("/admin/incentivos/insignias"))
                .andExpect(flash().attribute("mensaje", containsString("Constancia")));

        verify(incentivosApi).crearInsignia(argThat((InsigniaForm f) -> "Constancia".equals(f.getNombre())),
                eq("/subidas/insignias/n.png"));
    }

    @Test
    void editarSinElegirArchivoConservaLaImagen() throws Exception {
        mvc.perform(multipart("/admin/incentivos/insignias/3").file(SIN_ARCHIVO).param("nombre", "Serie 2"))
                .andExpect(redirectedUrl("/admin/incentivos/insignias"));

        verify(incentivosApi).editarInsignia(eq(3L), any(), isNull());
        verify(fotosService, never()).borrar(any());
    }

    @Test
    void rechazaUnaImagenQueNoEsJpg() throws Exception {
        doThrow(new RechazoDelServicioException("La imagen de la insignia tiene que ser JPG.", null))
                .when(fotosService).guardarUnaJpg(any(), eq("insignias"));

        mvc.perform(multipart("/admin/incentivos/insignias").file(UNA_IMAGEN).param("nombre", "Serie"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("La imagen de la insignia tiene que ser JPG."),
                        containsString("data-tipos=\"image/jpeg\""),
                        containsString("accept=\"image/jpeg\""))));

        verify(incentivosApi, never()).crearInsignia(any(), any());
    }

    @Test
    void siIncentivosRechazaSeBorraLaImagenRecienSubida() throws Exception {
        doThrow(new RechazoDelServicioException("Ya existe una insignia llamada Serie.", null))
                .when(incentivosApi).crearInsignia(any(), any());

        mvc.perform(multipart("/admin/incentivos/insignias").file(UNA_IMAGEN).param("nombre", "Serie"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"modal-insignia\""),
                        containsString("Ya existe una insignia llamada Serie."))));

        verify(fotosService).borrar(List.of("/subidas/insignias/n.png"));
    }

    @Test
    void reemplazarLaImagenBorraLaAnterior() throws Exception {
        mvc.perform(multipart("/admin/incentivos/insignias/3").file(UNA_IMAGEN).param("nombre", "Serie"))
                .andExpect(redirectedUrl("/admin/incentivos/insignias"));

        verify(incentivosApi).editarInsignia(eq(3L), any(), eq("/subidas/insignias/n.png"));
        verify(fotosService).borrar(List.of("/subidas/insignias/a.png"));
    }

    @Test
    void borrarUnaInsigniaBorraTambienSuImagen() throws Exception {
        when(incentivosApi.insigniasDelCatalogo()).thenReturn(List.of(
                new InsigniaDelCatalogoResponse(5L, "Vieja", null, "/subidas/insignias/v.png", null, null, false, false)));

        mvc.perform(multipart("/admin/incentivos/insignias/5/borrar"))
                .andExpect(redirectedUrl("/admin/incentivos/insignias"));

        verify(incentivosApi).borrarInsignia(5L);
        verify(fotosService).borrar(List.of("/subidas/insignias/v.png"));
    }
}
