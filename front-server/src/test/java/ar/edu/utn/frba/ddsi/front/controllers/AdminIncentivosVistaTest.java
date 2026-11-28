package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.catalogo.CategoriaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.CategoriaForm;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.MisionDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.MisionForm;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.TipoDeMision;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
class AdminIncentivosVistaTest {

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
    void comoAdminConDosCategorias() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
        when(sesionService.rolActivo(any())).thenReturn("ADMIN");
        when(sesionService.perfilActivo(any())).thenReturn(Optional.of(PerfilDeSesion.de("ADMIN", null, "admin", null)));
        when(incentivosApi.catalogo()).thenReturn(List.of(
                new CategoriaDelCatalogoResponse(1L, "Colaborador", 1, List.of(
                        new MisionDelCatalogoResponse(11L, "Manos a la Obra", "Registrá una donación de más de 20 bienes.",
                                20, "HABIL_DONADOR", true, 1L, "Empuje", "/subidas/insignias/e.png"),
                        new MisionDelCatalogoResponse(12L, "Primeros Pasos", "Doná 2 meses seguidos.",
                                2, "RACHA", false, 7L, "Pilar", "/subidas/insignias/p.png"))),
                new CategoriaDelCatalogoResponse(2L, "Sostenedor", 2, List.of())));
        when(incentivosApi.insigniasDelCatalogo()).thenReturn(List.of(
                new InsigniaDelCatalogoResponse(1L, "Empuje", null, "/subidas/insignias/e.png", 11L, "Manos a la Obra", true, true),
                new InsigniaDelCatalogoResponse(5L, "Serie", null, "/subidas/insignias/s.png", null, null, false, false),
                new InsigniaDelCatalogoResponse(6L, "Racha", null, null, null, null, false, false),
                new InsigniaDelCatalogoResponse(7L, "Pilar", null, "/subidas/insignias/p.png", 12L, "Primeros Pasos", false, false)));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void elCatalogoMuestraCadaCategoriaConSusMisionesEnOrden() throws Exception {
        mvc.perform(get("/admin/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<h2>Colaborador</h2>"),
                        containsString("1 misión activa"),
                        containsString("20 bienes en una sola donación"),
                        containsString("Retirada"),
                        containsString("Reactivar"),
                        containsString("Esta categoría todavía no tiene misiones."),
                        containsString("href=\"/admin/incentivos\" aria-current=\"page\""),
                        not(containsString("id=\"modal-mision\"")))));
    }

    @Test
    void editarUnaMisionAbreElModalConSusDatosYSinCambiarElTipo() throws Exception {
        mvc.perform(get("/admin/incentivos").param("mision", "11"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"modal-mision\""),
                        containsString("Editar Manos a la Obra"),
                        containsString("action=\"/admin/incentivos/misiones/11\""),
                        containsString("Empuje</option>"),
                        containsString("El tipo no se cambia"))));
    }

    @Test
    void crearUnaMisionLaMandaAIncentivosYAvisa() throws Exception {
        mvc.perform(post("/admin/incentivos/categorias/2/misiones")
                        .param("nombre", "Entregas en serie")
                        .param("descripcion", "Lográ 10 donaciones recibidas.")
                        .param("estrategia", "DONACION_EXITOSA")
                        .param("objetivo", "10")
                        .param("insigniaId", "5"))
                .andExpect(redirectedUrl("/admin/incentivos"))
                .andExpect(flash().attribute("mensaje", containsString("Entregas en serie")));

        ArgumentCaptor<MisionForm> enviada = ArgumentCaptor.forClass(MisionForm.class);
        verify(incentivosApi).crearMision(eq(2L), enviada.capture());
        assertEquals(TipoDeMision.DONACION_EXITOSA, enviada.getValue().getEstrategia());
        assertEquals(10, enviada.getValue().getObjetivo());
        assertEquals(5L, enviada.getValue().getInsigniaId());
    }

    @Test
    void laMisionNuevaOfreceDondeUbicarlaYPorDefectoAlFinal() throws Exception {
        mvc.perform(get("/admin/incentivos").param("nuevaMisionEn", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("<option value=\"1\">Al principio</option>"),
                        containsString("<option value=\"2\">Después de Manos a la Obra</option>"),
                        containsString("<option value=\"3\" selected=\"selected\">Después de Primeros Pasos (retirada) (al final)</option>"),
                        containsString("Las misiones se hacen en orden."))));
    }

    @Test
    void crearUnaMisionMandaLaPosicionElegida() throws Exception {
        mvc.perform(post("/admin/incentivos/categorias/1/misiones")
                        .param("nombre", "Bienvenida")
                        .param("descripcion", "Hacé tu primera donación.")
                        .param("estrategia", "DONACION_EXITOSA")
                        .param("objetivo", "1")
                        .param("insigniaId", "5")
                        .param("posicion", "1"))
                .andExpect(redirectedUrl("/admin/incentivos"));

        ArgumentCaptor<MisionForm> enviada = ArgumentCaptor.forClass(MisionForm.class);
        verify(incentivosApi).crearMision(eq(1L), enviada.capture());
        assertEquals(1, enviada.getValue().getPosicion());
    }

    @Test
    void editarUnaMisionNoOfreceMoverla() throws Exception {
        mvc.perform(get("/admin/incentivos").param("mision", "11"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"m-posicion\""))));
    }

    @Test
    void elFormularioDeMisionOfreceSoloInsigniasLibresConImagenYLaPropia() throws Exception {
        mvc.perform(get("/admin/incentivos").param("mision", "11"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Serie</option>"),
                        containsString("Empuje</option>"),
                        not(containsString("Racha</option>")),
                        not(containsString("Pilar</option>")))));
    }

    @Test
    void unaMisionIncompletaVuelveAlModalConElErrorEnCadaCampo() throws Exception {
        mvc.perform(post("/admin/incentivos/categorias/2/misiones")
                        .param("nombre", "Sin objetivo")
                        .param("descripcion", "x")
                        .param("objetivo", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Nueva misión en Sostenedor"),
                        containsString("Elegí el tipo de misión"),
                        containsString("El objetivo tiene que ser mayor a cero"),
                        containsString("Elegí la insignia que otorga la misión"))));

        verify(incentivosApi, never()).crearMision(any(), any());
    }

    @Test
    void laCategoriaNuevaOfreceDondeUbicarlaYPorDefectoAlFinal() throws Exception {
        mvc.perform(get("/admin/incentivos").param("categoria", "nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Al principio</option>"),
                        containsString("Después de Colaborador</option>"),
                        containsString("<option value=\"3\" selected=\"selected\">Después de Sostenedor (al final)</option>"),
                        containsString("queda sin misión en curso"))));
    }

    @Test
    void crearUnaCategoriaMandaLaPosicionElegida() throws Exception {
        mvc.perform(post("/admin/incentivos/categorias").param("nombre", "Puente").param("posicion", "2"))
                .andExpect(redirectedUrl("/admin/incentivos"));

        ArgumentCaptor<CategoriaForm> enviada = ArgumentCaptor.forClass(CategoriaForm.class);
        verify(incentivosApi).crearCategoria(enviada.capture());
        assertEquals(2, enviada.getValue().getPosicion());
    }

    @Test
    void renombrarUnaCategoriaNoOfreceMoverla() throws Exception {
        mvc.perform(get("/admin/incentivos").param("categoria", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Al principio</option>"))));
    }

    @Test
    void unNombreDeCategoriaRepetidoMuestraElRechazoDelServicio() throws Exception {
        doThrow(new RechazoDelServicioException("Ya existe una categoría llamada Colaborador.", null))
                .when(incentivosApi).crearCategoria(any(CategoriaForm.class));

        mvc.perform(post("/admin/incentivos/categorias").param("nombre", "Colaborador"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"modal-categoria\""),
                        containsString("Ya existe una categoría llamada Colaborador."))));
    }

    @Test
    void retirarUnaMisionAvisaQueQuienLaTeniaPasaALaSiguiente() throws Exception {
        mvc.perform(post("/admin/incentivos/misiones/11/vigencia").param("activa", "false").param("nombre", "Manos a la Obra"))
                .andExpect(redirectedUrl("/admin/incentivos"))
                .andExpect(flash().attribute("mensaje", containsString("quedó retirada")));

        verify(incentivosApi).cambiarVigenciaDeMision(11L, false);
    }
}
