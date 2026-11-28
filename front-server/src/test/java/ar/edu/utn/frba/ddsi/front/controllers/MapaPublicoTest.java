package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.services.DestacadosDeLaPortada;
import ar.edu.utn.frba.ddsi.front.services.EntregasDelMapa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes")
@AutoConfigureMockMvc(addFilters = false)
class MapaPublicoTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private EntregasDelMapa entregasDelMapa;
    @MockitoBean
    private DestacadosDeLaPortada destacados;

    @BeforeEach
    void datos() {
        EntidadResponse comedor = new EntidadResponse(4L, "COMEDOR_COMUNITARIO", "Comedor Los Peques", "Av. Gaona", 3900,
                null, null, "Floresta", "CABA", "1407", "peques@example.com", List.of(), -34.62, -58.48, "EMAIL");
        List<DonacionResponse> entregadas = IntStream.rangeClosed(1, 25)
                .mapToObj(i -> new DonacionResponse((long) i, 5L, "Ana Díaz", 1L, "Arroz", "Alimentos", null,
                        List.of(new BienDonadoResponse(10.0, "KG", "Arroz largo fino", null)), null, null,
                        "ENTREGADA", LocalDateTime.now().minusDays(30), LocalDateTime.now().minusDays(25 - i), 4L,
                        "Comedor Los Peques"))
                .toList();
        when(entregasDelMapa.datos()).thenReturn(new EntregasDelMapa.Datos(entregadas, List.of(comedor)));
        when(destacados.fotosPorDonacion()).thenReturn(Map.of());
    }

    @Test
    void laPaginaDelMapaTraeLosPuntosPeroNoLaFichaDeCadaDonacion() throws Exception {
        mvc.perform(get("/mapa"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("25 donaciones recibidas"),
                        containsString("25 donaciones entregadas"),
                        containsString("data-detalle=\"/mapa/entidades/\""),
                        not(containsString("detalle-de-donacion")))));
    }

    @Test
    void laFichaDeUnaEntidadTraeSusUltimasEntregasYCuentaElResto() throws Exception {
        mvc.perform(get("/mapa/entidades/{id}", 4L))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("detalle-de-entidad"),
                        containsString("Comedor Los Peques"),
                        containsString("Y 5 entregas más anteriores."),
                        not(containsString("<html")))));
    }
}
