package ar.edu.utn.frba.ddsi.donaciones;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoCreateDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.CargaDonacionCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prometheus lee /actuator/prometheus sin token, y ahí aparecen las métricas técnicas y
// las de negocio, etiquetadas con el nombre del servicio.
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
@ActiveProfiles("test")
@Transactional
class ObservabilidadTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private DonacionService donacionService;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubcategoriaRepository subcategoriaRepository;

    @Test
    void lasMetricasSeLeenSinTokenYLlevanElNombreDelServicio() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("application=\"donaciones-service\"")))
                .andExpect(content().string(containsString("jvm_memory_used_bytes")));
    }

    @Test
    void cadaDonacionRegistradaSeCuentaPorCategoria() throws Exception {
        Subcategoria arroz = subcategoriaRepository.save(new Subcategoria("Arroz",
                categoriaRepository.save(new Categoria("Alimentos secos"))));
        Donante ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111222"), null, null, new ContactoEmail("ana@example.com")));

        donacionService.create(new CargaDonacionCreateRequest(ana.getId(), "Arroz para el comedor",
                List.of(new BienDonadoCreateDTO(null, arroz.getId(), 5.0, "KILOGRAMOS", "NUEVO", null, null)), null));

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(content().string(containsString(
                        "donatrack_donaciones_registradas_total{application=\"donaciones-service\",categoria=\"Alimentos secos\"} 1.0")));
    }

    // En los tests no hay RabbitMQ: el servicio está vivo (no hay que reiniciarlo) pero no
    // listo para atender todo, y las dos probes lo distinguen.
    @Test
    void sinLaColaElServicioSigueVivoPeroNoListo() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"UP\"")));
        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(containsString("rabbit")));
    }

    @Test
    void elRestoDeActuatorSigueProtegido() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }
}
