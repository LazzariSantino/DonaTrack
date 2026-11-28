package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.ResumenNecesidadesResponse;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoRecurrente;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroNecesidades;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Flujo 2: la entidad declara una extraordinaria y una recurrente y las ve en su listado
// con 0 % de cobertura. El listado se pagina y se filtra en el servicio, no en el front.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NecesidadesDeLaEntidadTest {

    private static final PageRequest PRIMERA = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));

    @Autowired
    private NecesidadService necesidadService;
    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubcategoriaRepository subcategoriaRepository;

    private EntidadBeneficiaria comedor;
    private EntidadBeneficiaria hogar;
    private Subcategoria sillas;
    private Subcategoria fideos;

    @BeforeEach
    void cargar() {
        sillas = subcategoriaRepository.save(new Subcategoria("Sillas", categoriaRepository.save(new Categoria("Muebles"))));
        fideos = subcategoriaRepository.save(new Subcategoria("Fideos secos", categoriaRepository.save(new Categoria("Alimentos"))));
        comedor = entidad("Comedor Los Peques", "peques@example.com");
        hogar = entidad("Hogar San José", "hogar@example.com");
    }

    @Test
    void registraUnaExtraordinariaYUnaRecurrenteConCoberturaCero() {
        NecesidadResponse extraordinaria = necesidadService.create(this.extraordinaria(comedor, "Inundación en el comedor"));
        NecesidadResponse recurrente = necesidadService.create(this.recurrente(comedor));

        assertEquals("EXTRAORDINARIA", extraordinaria.tipoNecesidad());
        assertEquals("Inundación en el comedor", extraordinaria.motivo());
        assertEquals("Sillas", extraordinaria.subcategoriaNombre());
        assertEquals(0, extraordinaria.porcentajeCobertura());
        assertEquals("ABIERTA", extraordinaria.estado());
        assertEquals(30, extraordinaria.cantidadPendiente());
        assertNull(extraordinaria.proximaRenovacion());

        assertEquals("RECURRENTE", recurrente.tipoNecesidad());
        assertEquals("Semanal", recurrente.frecuencia());
        assertEquals(0, recurrente.porcentajeCobertura());
        assertNull(recurrente.motivo());
        assertNotNull(recurrente.inicioPeriodo());
        assertEquals(recurrente.inicioPeriodo().plusDays(7), recurrente.proximaRenovacion());
    }

    @Test
    void laExtraordinariaSinMotivoNoSeRegistra() {
        assertThrows(BusinessException.class, () -> necesidadService.create(this.extraordinaria(comedor, "  ")));

        assertEquals(0, necesidadService.resumir(FiltroNecesidades.ninguno().deLaEntidad(comedor.getId())).total());
    }

    @Test
    void cadaEntidadListaSoloLasSuyasPaginadasYFiltradas() {
        necesidadService.create(this.extraordinaria(comedor, "Inundación"));
        necesidadService.create(this.recurrente(comedor));
        necesidadService.create(this.recurrente(comedor));
        necesidadService.create(this.extraordinaria(hogar, "Mudanza"));

        FiltroNecesidades delComedor = FiltroNecesidades.ninguno().deLaEntidad(comedor.getId());
        Pagina<NecesidadResponse> primera = necesidadService.buscar(delComedor, Set.of(), PageRequest.of(0, 2, Sort.by("id")));
        assertEquals(2, primera.contenido().size());
        assertEquals(3, primera.totalElementos());
        assertEquals(2, primera.totalPaginas());

        FiltroNecesidades recurrentes = new FiltroNecesidades(comedor.getId(), new TipoRecurrente(), null, null);
        assertEquals(2, necesidadService.buscar(recurrentes, Set.of(), PRIMERA).totalElementos());

        Pagina<NecesidadResponse> abiertas = necesidadService.buscar(delComedor,
                Set.of(EstadoNecesidad.ABIERTA, EstadoNecesidad.PARCIALMENTE_CUBIERTA), PageRequest.of(0, 2, Sort.by("id")));
        assertEquals(3, abiertas.totalElementos());
        assertEquals(2, abiertas.contenido().size());
        assertEquals(0, necesidadService.buscar(delComedor, Set.of(EstadoNecesidad.SATISFECHA), PRIMERA).totalElementos());

        ResumenNecesidadesResponse resumen = necesidadService.resumir(delComedor);
        assertEquals(new ResumenNecesidadesResponse(3, 3, 0, 1, 2), resumen);
        assertEquals(4, necesidadService.resumir(FiltroNecesidades.ninguno()).total());
    }

    @Test
    void lasVigentesVanConLasRecurrentesPrimeroYLasCerradasPasanAlHistorial() {
        NecesidadResponse inundacion = necesidadService.create(this.extraordinaria(comedor, "Inundación"));
        NecesidadResponse fideosSemanales = necesidadService.create(this.recurrente(comedor));
        NecesidadResponse mudanza = necesidadService.create(this.extraordinaria(comedor, "Mudanza"));
        necesidadService.delete(mudanza.id());

        FiltroNecesidades delComedor = FiltroNecesidades.ninguno().deLaEntidad(comedor.getId());
        Pagina<NecesidadResponse> vigentes = necesidadService.buscar(
                delComedor.en(FiltroNecesidades.Vigencia.VIGENTES), Set.of(), PRIMERA);
        assertEquals(java.util.List.of(fideosSemanales.id(), inundacion.id()),
                vigentes.contenido().stream().map(NecesidadResponse::id).toList());

        Pagina<NecesidadResponse> pasadas = necesidadService.buscar(
                delComedor.en(FiltroNecesidades.Vigencia.PASADAS), Set.of(), PRIMERA);
        assertEquals(1, pasadas.totalElementos());
        NecesidadResponse cerrada = pasadas.contenido().getFirst();
        assertEquals(mudanza.id(), cerrada.id());
        assertEquals(true, cerrada.cerrada());
        assertNotNull(cerrada.fechaCierre());
    }

    @Test
    void elHistorialSeBuscaPorTexto() {
        necesidadService.delete(necesidadService.create(this.extraordinaria(comedor, "Inundación")).id());
        necesidadService.delete(necesidadService.create(this.recurrente(comedor)).id());

        FiltroNecesidades pasadas = FiltroNecesidades.ninguno().deLaEntidad(comedor.getId())
                .en(FiltroNecesidades.Vigencia.PASADAS);
        assertEquals(1, necesidadService.buscar(pasadas.conTexto("inundac"), Set.of(), PRIMERA).totalElementos());
        assertEquals(1, necesidadService.buscar(pasadas.conTexto("FIDEOS"), Set.of(), PRIMERA).totalElementos());
        assertEquals(2, necesidadService.buscar(pasadas, Set.of(), PRIMERA).totalElementos());
    }

    private NecesidadCreateRequest extraordinaria(EntidadBeneficiaria entidad, String motivo) {
        return new NecesidadCreateRequest("Sillas para el comedor", motivo, sillas.getId(), 30, "UNIDADES",
                "EXTRAORDINARIA", null, null, entidad.getId());
    }

    private NecesidadCreateRequest recurrente(EntidadBeneficiaria entidad) {
        return new NecesidadCreateRequest("Fideos para el menú", null, fideos.getId(), 100, "UNIDADES",
                "RECURRENTE", "Semanal", 7, entidad.getId());
    }

    private EntidadBeneficiaria entidad(String razonSocial, String email) {
        return entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO, razonSocial,
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"), new ContactoEmail(email)));
    }
}
