package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.ResumenEntidadesResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ListadoDeEntidadesTest {

    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private EntidadBeneficiariaService entidadService;

    private EntidadBeneficiaria primera;

    @BeforeEach
    void cargar() {
        for (int i = 0; i < 25; i++) {
            EntidadBeneficiaria entidad = entidadRepository.save(new EntidadBeneficiaria(null,
                    i % 5 == 0 ? TipoEntidad.ESCUELA : TipoEntidad.COMEDOR_COMUNITARIO,
                    String.format("Zeta Solidaria %02d", i),
                    new Direccion("Mitre", 100 + i, null, null, i < 3 ? "Barracas" : "Palermo", "CABA", "1000"),
                    new ContactoEmail("zeta" + i + "@example.com")));
            if (i % 2 == 0) {
                entidad.setLatitud(-34.6);
                entidad.setLongitud(-58.4);
            }
            if (i == 0) {
                primera = entidad;
            }
        }
        EntidadBeneficiaria dadaDeBaja = entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.ESCUELA,
                "Zeta Solidaria cerrada", new Direccion("Mitre", 1, null, null, "Palermo", "CABA", "1000"),
                new ContactoEmail("cerrada@example.com")));
        dadaDeBaja.setFechaBaja(LocalDateTime.now());
    }

    @Test
    void seListaDeAVeinteYSinLasDadasDeBaja() {
        Pagina<EntidadResponse> pagina = buscar(new FiltroEntidades("zeta solidaria", null, null, false), 0);

        assertEquals(20, pagina.contenido().size());
        assertEquals(25, pagina.totalElementos());
        assertEquals(2, pagina.totalPaginas());
        assertEquals("Zeta Solidaria 00", pagina.contenido().get(0).razonSocial());
        assertEquals(5, buscar(new FiltroEntidades("zeta solidaria", null, null, false), 1).contenido().size());
    }

    @Test
    void elTextoBuscaTambienEnElBarrio() {
        assertEquals(3, buscar(new FiltroEntidades("barracas", null, null, false), 0).totalElementos());
    }

    @Test
    void seFiltraPorTipoIdsYSinUbicar() {
        assertEquals(5, buscar(new FiltroEntidades("zeta", TipoEntidad.ESCUELA, null, false), 0).totalElementos());
        assertEquals(12, buscar(new FiltroEntidades("zeta", null, null, true), 0).totalElementos());
        Pagina<EntidadResponse> porId = buscar(new FiltroEntidades(null, null, List.of(primera.getId()), false), 0);
        assertEquals(1, porId.totalElementos());
        assertEquals(primera.getId(), porId.contenido().get(0).id());
    }

    @Test
    void elResumenCuentaPorTipoSinTraerLasEntidades() {
        ResumenEntidadesResponse resumen = entidadService.resumir(new FiltroEntidades("zeta", null, null, false));

        assertEquals(25, resumen.total());
        assertEquals(5, resumen.porTipo().get("ESCUELA"));
        assertEquals(20, resumen.porTipo().get("COMEDOR_COMUNITARIO"));
        assertTrue(resumen.porTipo().containsKey("MERENDERO"));
    }

    private Pagina<EntidadResponse> buscar(FiltroEntidades filtro, int pagina) {
        return entidadService.buscar(filtro, PageRequest.of(pagina, 20, Sort.by("razonSocial").and(Sort.by("id"))));
    }
}
