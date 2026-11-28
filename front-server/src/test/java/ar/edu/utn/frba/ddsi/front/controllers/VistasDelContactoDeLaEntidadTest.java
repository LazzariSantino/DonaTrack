package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.ResumenDeNecesidades;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// El registro y el perfil de la entidad muestran el selector del canal de contacto. Misma
// configuración que las otras pruebas de vistas, para que compartan el contexto.
@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class VistasDelContactoDeLaEntidadTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void elRegistroDeLaEntidadPreguntaSiAvisarPorWhatsappOSms() throws Exception {
        mvc.perform(get("/registro").param("rol", "entidad"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"canal-entidad\""),
                        containsString("value=\"WHATSAPP\""),
                        containsString("value=\"SMS\""))));
    }

    @Test
    void elPerfilDeLaEntidadMuestraElTipoDeContactoElegido() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("comedor", null, "ROLE_ENTIDAD"));
        when(sesionService.rolActivo(any())).thenReturn("ENTIDAD");
        when(sesionService.personaIdActiva(any())).thenReturn(3L);
        when(sesionService.perfilActivo(any())).thenReturn(
                Optional.of(PerfilDeSesion.de("ENTIDAD", 3L, "Comedor Los Girasoles", "comedor@gmail.com")));
        when(donacionesApi.entidad(3L)).thenReturn(new EntidadResponse(3L, "COMEDOR_COMUNITARIO",
                "Comedor Los Girasoles", "Av. Amancio Alcorta", 2340, null, null, "Barracas", "CABA", "C1283",
                "+541143000000", List.of("comedor@gmail.com"), null, null, "SMS"));
        when(donacionesApi.resumenDeLaEntidad(3L)).thenReturn(ResumenDeDonaciones.VACIO);
        when(donacionesApi.resumenDeNecesidadesDe(3L)).thenReturn(ResumenDeNecesidades.VACIO);

        mvc.perform(get("/entidad/perfil"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"p-tipo-medio\""),
                        containsString("<option value=\"SMS\" selected=\"selected\">SMS</option>"))));
    }

    @Test
    void losRepresentantesSeAgreganYSeQuitanEnSuTarjetaYNoEnEditarDatos() throws Exception {
        this.comoComedor(List.of("ana@gmail.com", "beto@gmail.com"));

        mvc.perform(get("/entidad/perfil"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("action=\"/entidad/perfil/representantes\""),
                        containsString("action=\"/entidad/perfil/representantes/quitar\""),
                        containsString("value=\"beto@gmail.com\""),
                        not(containsString("id=\"p-representantes\"")))));
    }

    @Test
    void agregarUnRepresentanteSumaSuCorreoAlosQueYaEstan() throws Exception {
        EntidadResponse comedor = this.comoComedor(List.of("ana@gmail.com"));

        mvc.perform(post("/entidad/perfil/representantes").param("correo", " Beto@Gmail.com "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/entidad/perfil#representantes"));

        verify(donacionesApi).actualizarRepresentantes(comedor, List.of("ana@gmail.com", "beto@gmail.com"));
    }

    @Test
    void unCorreoInvalidoORepetidoNoSeAgrega() throws Exception {
        this.comoComedor(List.of("ana@gmail.com"));

        mvc.perform(post("/entidad/perfil/representantes").param("correo", "sin-arroba"))
                .andExpect(flash().attribute("mensaje", "Escribí un correo válido, por ejemplo juanperez@gmail.com."));
        mvc.perform(post("/entidad/perfil/representantes").param("correo", "ANA@gmail.com"))
                .andExpect(flash().attribute("mensaje", "Ese correo ya representa a la entidad."));

        verify(donacionesApi, never()).actualizarRepresentantes(any(), any());
    }

    @Test
    void seQuitaUnRepresentantePeroNoElUltimo() throws Exception {
        EntidadResponse comedor = this.comoComedor(List.of("ana@gmail.com", "beto@gmail.com"));

        mvc.perform(post("/entidad/perfil/representantes/quitar").param("correo", "beto@gmail.com"))
                .andExpect(redirectedUrl("/entidad/perfil#representantes"));
        verify(donacionesApi).actualizarRepresentantes(comedor, List.of("ana@gmail.com"));

        this.comoComedor(List.of("ana@gmail.com"));
        mvc.perform(post("/entidad/perfil/representantes/quitar").param("correo", "ana@gmail.com"))
                .andExpect(flash().attribute("mensaje", "La entidad tiene que tener al menos un representante."));
        verify(donacionesApi, never()).actualizarRepresentantes(any(), eq(List.of()));
    }

    private EntidadResponse comoComedor(List<String> representantes) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("comedor", null, "ROLE_ENTIDAD"));
        when(sesionService.rolActivo(any())).thenReturn("ENTIDAD");
        when(sesionService.personaIdActiva(any())).thenReturn(3L);
        when(sesionService.perfilActivo(any())).thenReturn(
                Optional.of(PerfilDeSesion.de("ENTIDAD", 3L, "Comedor Los Girasoles", "comedor@gmail.com")));
        EntidadResponse comedor = new EntidadResponse(3L, "COMEDOR_COMUNITARIO",
                "Comedor Los Girasoles", "Av. Amancio Alcorta", 2340, null, null, "Barracas", "CABA", "C1283",
                "+541143000000", representantes, null, null, "SMS");
        when(donacionesApi.entidad(3L)).thenReturn(comedor);
        when(donacionesApi.resumenDeLaEntidad(3L)).thenReturn(ResumenDeDonaciones.VACIO);
        when(donacionesApi.resumenDeNecesidadesDe(3L)).thenReturn(ResumenDeNecesidades.VACIO);
        return comedor;
    }
}
