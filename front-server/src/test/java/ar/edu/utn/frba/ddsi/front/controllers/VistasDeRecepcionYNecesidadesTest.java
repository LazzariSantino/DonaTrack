package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.CategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.SubcategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.PeriodoResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.ResumenDeNecesidades;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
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
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Renderiza de punta a punta las pantallas de los flujos 2 y 3 con los servicios simulados:
// así un error en la plantilla aparece en el build y no recién en la demo.
@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class VistasDeRecepcionYNecesidadesTest {

    private static final SubcategoriaResponse SILLAS = new SubcategoriaResponse(1L, "Sillas", 10L, "Muebles", "DURABLE");
    private static final SubcategoriaResponse FIDEOS = new SubcategoriaResponse(2L, "Fideos secos", 20L, "Alimentos", "PERECEDERO");

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

    @BeforeEach
    void catalogo() {
        when(donacionesApi.subcategorias()).thenReturn(List.of(SILLAS, FIDEOS));
        when(donacionesApi.categorias()).thenReturn(List.of(new CategoriaResponse(10L, "Muebles", "DURABLE"),
                new CategoriaResponse(20L, "Alimentos", "PERECEDERO")));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    // Sin los filtros de seguridad: el rol lo ve @PreAuthorize y la sesión la responde el mock.
    private void comoRol(String rol) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("prueba", null, "ROLE_" + rol));
        when(sesionService.rolActivo(any())).thenReturn(rol);
        when(sesionService.personaIdActiva(any())).thenReturn(3L);
        when(sesionService.perfilActivo(any())).thenReturn(
                Optional.of(PerfilDeSesion.de(rol, 3L, "Comedor Los Peques", "peques@example.com")));
    }

    @Test
    void elFormularioDeRecepcionTraeUnaFilaYLaPlantillaParaAgregarOtras() throws Exception {
        this.comoRol("ADMIN");

        mvc.perform(get("/admin/registro"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"bienes[0].subcategoriaId\"")))
                .andExpect(content().string(containsString("name=\"bienes[IDX].descripcion\"")))
                .andExpect(content().string(containsString("name=\"bienes[0].foto\"")))
                .andExpect(content().string(containsString("Confirmar recepción en depósito")));
    }

    @Test
    void confirmaElLoteYAvisaEnCuantasDonacionesSeDividio() throws Exception {
        this.comoRol("ADMIN");
        when(donacionesApi.recibirLote(eq(7L), anyList(), anyList())).thenReturn(List.of(
                donacion("Sillas", "USADO", null), donacion("Fideos secos", null, LocalDate.of(2027, 7, 1))));

        mvc.perform(multipart("/admin/registro")
                        .file(new MockMultipartFile("bienes[0].foto", "", "image/jpeg", new byte[0]))
                        .param("donanteId", "7")
                        .param("bienes[0].categoria", "Muebles").param("bienes[0].subcategoriaId", "1")
                        .param("bienes[0].descripcion", "Sillas de madera").param("bienes[0].cantidad", "6")
                        .param("bienes[0].unidad", "UNIDADES").param("bienes[0].estadoFisico", "USADO")
                        .param("bienes[1].categoria", "Alimentos").param("bienes[1].subcategoriaId", "2")
                        .param("bienes[1].descripcion", "Fideos").param("bienes[1].cantidad", "100")
                        .param("bienes[1].unidad", "UNIDADES").param("bienes[1].fechaDeVencimiento", "2027-07-01")
                        )
                .andExpect(redirectedUrl("/admin/inventario"))
                .andExpect(flash().attribute("mensaje", containsString("El lote se dividió en 2 donaciones")));

        verify(donacionesApi).recibirLote(eq(7L), anyList(), eq(java.util.Arrays.asList(null, null)));
    }

    @Test
    void unBienIncompletoVuelveAlFormularioConElErrorEnSuFila() throws Exception {
        this.comoRol("ADMIN");

        mvc.perform(multipart("/admin/registro")
                        .param("donanteId", "7")
                        .param("bienes[0].categoria", "Muebles").param("bienes[0].subcategoriaId", "1")
                        .param("bienes[0].descripcion", "Sillas").param("bienes[0].cantidad", "-3")
                        .param("bienes[0].unidad", "UNIDADES")
                        )
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La cantidad tiene que ser mayor a cero")))
                .andExpect(content().string(containsString("value=\"Sillas\"")));
    }

    @Test
    void unAlimentoYaVencidoVuelveConElErrorEnLaFechaYNoSeEnvia() throws Exception {
        this.comoRol("ADMIN");

        mvc.perform(multipart("/admin/registro")
                        .param("donanteId", "7")
                        .param("bienes[0].categoria", "Alimentos").param("bienes[0].subcategoriaId", "2")
                        .param("bienes[0].descripcion", "Fideos").param("bienes[0].cantidad", "10")
                        .param("bienes[0].unidad", "UNIDADES")
                        .param("bienes[0].fechaDeVencimiento", LocalDate.now().minusDays(1).toString())
                        )
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "<small class=\"f-error\">La fecha de vencimiento ya pasó: no se puede recibir un bien vencido</small>")));

        verify(donacionesApi, never()).recibirLote(any(), anyList(), anyList());
    }

    @Test
    void elRechazoDelServicioSobreUnBienSeMuestraEnSuCampo() throws Exception {
        this.comoRol("ADMIN");
        String cuerpo = "{\"error\":\"bad_request\",\"message\":\"La fecha de vencimiento ya pasó\","
                + "\"campo\":\"bienes[1].fechaVencimiento\"}";
        when(donacionesApi.recibirLote(eq(7L), anyList(), anyList())).thenThrow(RechazoDelServicioException.de(
                WebClientResponseException.create(400, "Bad Request", HttpHeaders.EMPTY,
                        cuerpo.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8)));

        mvc.perform(multipart("/admin/registro")
                        .param("donanteId", "7")
                        .param("bienes[0].categoria", "Muebles").param("bienes[0].subcategoriaId", "1")
                        .param("bienes[0].descripcion", "Sillas").param("bienes[0].cantidad", "6")
                        .param("bienes[0].unidad", "UNIDADES").param("bienes[0].estadoFisico", "USADO")
                        .param("bienes[1].categoria", "Alimentos").param("bienes[1].subcategoriaId", "2")
                        .param("bienes[1].descripcion", "Fideos").param("bienes[1].cantidad", "10")
                        .param("bienes[1].unidad", "UNIDADES")
                        .param("bienes[1].fechaDeVencimiento", LocalDate.now().plusMonths(3).toString())
                        )
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<small class=\"f-error\">La fecha de vencimiento ya pasó</small>")))
                .andExpect(content().string(not(containsString("aviso aviso-error"))));
    }

    @Test
    void laEntidadVeSusNecesidadesConCoberturaYPeriodo() throws Exception {
        this.comoRol("ENTIDAD");
        when(sesionService.personaIdActiva(any())).thenReturn(3L);
        when(donacionesApi.resumenDeNecesidadesDe(3L)).thenReturn(new ResumenDeNecesidades(2, 2, 0, 1, 1));
        when(donacionesApi.necesidadesDe(eq(3L), isNull(), anyList(), eq("VIGENTES"), isNull(), anyInt(), anyInt()))
                .thenReturn(Pagina.de(List.of(
                        necesidad(1L, "EXTRAORDINARIA", "Inundación en el comedor", "Sillas", null, null),
                        necesidad(2L, "RECURRENTE", null, "Fideos secos", "Semanal", 7)), 0, 20, 2));
        when(donacionesApi.necesidadesDe(eq(3L), isNull(), anyList(), eq("PASADAS"), isNull(), anyInt(), anyInt()))
                .thenReturn(Pagina.de(List.of(), 0, 10, 0));

        mvc.perform(get("/entidad/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inundación en el comedor")))
                .andExpect(content().string(containsString("30 unidades de Sillas")))
                .andExpect(content().string(containsString("Pedido único")))
                .andExpect(content().string(containsString("Recurrente · semanal")))
                .andExpect(content().string(containsString("vuelve a pedir")))
                .andExpect(content().string(containsString("0 de 30 unidades")))
                .andExpect(content().string(containsString("Faltan 30 unidades")))
                .andExpect(content().string(containsString("Todavía no hay necesidades cubiertas ni cerradas.")))
                .andExpect(content().string(not(containsString(">Satisfecha<"))));
    }

    @Test
    void laRecurrenteMuestraSusPeriodosYElHistorialSeBuscaConSuPaginado() throws Exception {
        this.comoRol("ENTIDAD");
        when(sesionService.personaIdActiva(any())).thenReturn(3L);
        when(donacionesApi.resumenDeNecesidadesDe(3L)).thenReturn(new ResumenDeNecesidades(1, 1, 0, 0, 1));
        NecesidadResponse base = necesidad(2L, "RECURRENTE", null, "Fideos secos", "Semanal", 7);
        LocalDateTime hace = LocalDateTime.now().minusDays(9);
        NecesidadResponse conPeriodos = new NecesidadResponse(base.id(), base.descripcion(), base.motivo(),
                base.subcategoria(), base.subcategoriaNombre(), base.categoriaNombre(), base.asignaciones(),
                base.cantidadRequerida(), base.unidad(), 0, 0, 0, 30, 30, 0, "ABIERTA", "RECURRENTE", "Semanal", 7,
                hace, hace.plusDays(7), hace.plusDays(14), 30.0, 3L, "Comedor Los Peques", false, false, null,
                List.of(new PeriodoResponse(hace, hace.plusDays(7), 30, true)));
        NecesidadResponse cerrada = new NecesidadResponse(5L, "Sillas para el comedor", "Inundación", 1L, "Sillas",
                "Muebles", List.of(), 30, "UNIDADES", 10, 10, 0, 20, 20, 33, "PARCIALMENTE_CUBIERTA",
                "EXTRAORDINARIA", null, null, null, null, null, null, 3L, "Comedor Los Peques", true, true,
                LocalDateTime.of(2026, 11, 12, 10, 0), List.of());
        when(donacionesApi.necesidadesDe(eq(3L), isNull(), anyList(), eq("VIGENTES"), isNull(), anyInt(), anyInt()))
                .thenReturn(Pagina.de(List.of(conPeriodos), 0, 20, 1));
        when(donacionesApi.necesidadesDe(eq(3L), isNull(), anyList(), eq("PASADAS"), eq("sillas"), eq(1), eq(10)))
                .thenReturn(Pagina.de(List.of(cerrada), 1, 10, 11));

        mvc.perform(get("/entidad/necesidades").param("hbuscar", "sillas").param("hpagina", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Períodos anteriores · 1 de 1 completo"),
                        containsString("30 de 30 unidades"),
                        containsString("Historial de necesidades"),
                        containsString("Cerrada"),
                        containsString("12/11/2026"),
                        containsString("hpagina=1"),
                        containsString("#historial"))));
    }

    @Test
    void elPanelDeLaEntidadMuestraLoAsignadoYLoRecibidoDeCadaNecesidad() throws Exception {
        this.comoRol("ENTIDAD");
        when(donacionesApi.resumenDeLaEntidad(3L)).thenReturn(ResumenDeDonaciones.VACIO);
        when(donacionesApi.resumenDeNecesidadesDe(3L)).thenReturn(new ResumenDeNecesidades(1, 1, 0, 1, 0));
        when(donacionesApi.donacionesRecibidasPor(eq(3L), any())).thenReturn(Pagina.de(List.of(), 0, 4, 0));
        when(donacionesApi.necesidadesDe(eq(3L), isNull(), anyList(), anyInt(), anyInt()))
                .thenReturn(Pagina.de(List.of(new NecesidadResponse(1L, "Para el comedor", "Inundación", 1L, "Sillas",
                        "Muebles", List.of(), 30, "UNIDADES", 18, 10, 8, 20, 12, 33, "PARCIALMENTE_CUBIERTA",
                        "EXTRAORDINARIA", null, null, null, null, null, null, 3L, "Comedor Los Peques")), 0, 5, 1));

        mvc.perform(get("/panel"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<th>Asignado</th><th>Recibido</th>")))
                .andExpect(content().string(containsString(">18 unidades</td>")))
                .andExpect(content().string(containsString(">10 de 30 unidades · 33 %</td>")));
    }

    private static DonacionResponse donacion(String subcategoria, String estado, LocalDate vence) {
        return new DonacionResponse(1L, 7L, "Ana", 1L, subcategoria, "Muebles", subcategoria, List.of(), vence, estado,
                "EN_DEPOSITO", null, null, null, null);
    }

    private static NecesidadResponse necesidad(Long id, String tipo, String motivo, String subcategoria,
                                               String frecuencia, Integer dias) {
        LocalDateTime inicio = dias == null ? null : LocalDateTime.now().minusDays(2);
        return new NecesidadResponse(id, "Para el comedor", motivo, 1L, subcategoria, "Muebles", List.of(), 30,
                "UNIDADES", 0, 0, 0, 30, 30, 0, "ABIERTA", tipo, frecuencia, dias, inicio, inicio,
                inicio == null ? null : inicio.plusDays(dias), null, 3L, "Comedor Los Peques");
    }
}
