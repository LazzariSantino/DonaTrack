package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoCreateDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.CargaDonacionCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroEntidades;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroNecesidades;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BajaLogicaTest {

    @Autowired
    private DonanteService donanteService;
    @Autowired
    private DonacionService donacionService;
    @Autowired
    private EntidadBeneficiariaService entidadService;
    @Autowired
    private NecesidadService necesidadService;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private DonacionRepository donacionRepository;
    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private NecesidadRepository necesidadRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubcategoriaRepository subcategoriaRepository;
    @Autowired
    private BienRepository bienRepository;
    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private DonacionesEventPublisher eventos;

    private Subcategoria camperas;
    private Bien campera;
    private Donante ana;
    private Donacion donacionDeAna;
    private EntidadBeneficiaria comedor;

    @BeforeEach
    void cargar() {
        camperas = subcategoriaRepository.save(new Subcategoria("Camperas", categoriaRepository.save(new Categoria("Ropa"))));
        campera = bienRepository.save(new Bien("Campera de abrigo", camperas));
        ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111222"), null, null, new ContactoEmail("ana@example.com")));
        donacionDeAna = donacionRepository.save(donacion(ana));
        comedor = entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO,
                "Comedor Los Peques", new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"),
                new ContactoEmail("peques@example.com")));
    }

    @Test
    void unaPersonaDonanteConDonacionesSeDaDeBajaYSuHistorialQueda() {
        donanteService.deleteById(ana.getId());
        refrescar();

        assertTrue(donanteRepository.findById(ana.getId()).orElseThrow().estaDadoDeBaja());
        assertTrue(donanteService.listar(PageRequest.of(0, 100)).contenido().stream().noneMatch(donante -> donante.id().equals(ana.getId())));
        assertThrows(ResourceNotFoundException.class, () -> donanteService.findById(ana.getId()));
        assertEquals(ana.getId(), donacionService.findById(donacionDeAna.getId()).donanteId());
        verify(eventos).publicarDonanteDadoDeBaja(ana.getId());
    }

    @Test
    void unaBajaNoSeRepite() {
        donanteService.deleteById(ana.getId());
        refrescar();

        assertThrows(ResourceNotFoundException.class, () -> donanteService.deleteById(ana.getId()));
    }

    @Test
    void elAltaIncompletaSeBorraDeVerdadSoloSiNoTieneDonaciones() {
        Donante sinDonaciones = donanteRepository.save(new PersonaHumana("Beto", "Gómez", null,
                new Documento(TipoDocumento.DNI, "30111223"), null, null, new ContactoEmail("beto@example.com")));

        donacionService.create(new CargaDonacionCreateRequest(ana.getId(), "Recepción en depósito",
                List.of(new BienDonadoCreateDTO("Campera de abrigo", camperas.getId(), 2.0, "UNIDADES", "NUEVO", null, null)),
                null));
        refrescar();

        donanteService.eliminarAltaIncompleta(sinDonaciones.getId());
        refrescar();

        assertFalse(donanteRepository.findById(sinDonaciones.getId()).isPresent());
        assertThrows(ConflictException.class, () -> donanteService.eliminarAltaIncompleta(ana.getId()));
    }

    @Test
    void unaNecesidadDadaDeBajaNoSeListaNiEntraAlMatchmaking() {
        Necesidad abrigo = necesidadRepository.save(new Necesidad("Abrigo", camperas, 10, Unidad.UNIDADES, comedor));

        necesidadService.delete(abrigo.getId());
        refrescar();

        assertTrue(necesidadRepository.findById(abrigo.getId()).orElseThrow().estaDadaDeBaja());
        assertTrue(necesidadRepository.findNecesidadesBySubcategoriaId(camperas.getId()).isEmpty());
        assertEquals(0, necesidadService.buscar(FiltroNecesidades.ninguno(), Set.of(), PageRequest.of(0, 20))
                .totalElementos());
        assertThrows(ResourceNotFoundException.class, () -> necesidadService.findById(abrigo.getId()));
    }

    @Test
    void unaNecesidadConDonacionesEnCaminoNoSeDaDeBaja() {
        Necesidad abrigo = new Necesidad("Abrigo", camperas, 10, Unidad.UNIDADES, comedor);
        abrigo.agregarAsignacion(donacionDeAna);
        donacionDeAna.asignar();
        donacionRepository.save(donacionDeAna);
        necesidadRepository.save(abrigo);

        assertThrows(ConflictException.class, () -> necesidadService.delete(abrigo.getId()));
        assertFalse(necesidadRepository.findById(abrigo.getId()).orElseThrow().estaDadaDeBaja());
    }

    @Test
    void laBajaDeLaEntidadDaDeBajaSusNecesidades() {
        Necesidad abrigo = necesidadRepository.save(new Necesidad("Abrigo", camperas, 10, Unidad.UNIDADES, comedor));
        refrescar();

        entidadService.deleteById(comedor.getId());
        refrescar();

        assertTrue(entidadRepository.findById(comedor.getId()).orElseThrow().estaDadaDeBaja());
        assertTrue(necesidadRepository.findById(abrigo.getId()).orElseThrow().estaDadaDeBaja());
        assertTrue(entidadService.buscar(FiltroEntidades.ninguno(), PageRequest.of(0, 100)).contenido().stream().noneMatch(entidad -> entidad.id().equals(comedor.getId())));
        assertThrows(ResourceNotFoundException.class, () -> entidadService.findById(comedor.getId()));
    }

    private Donacion donacion(Donante donante) {
        return new Donacion(donante, "Camperas", camperas,
                List.of(new BienDonado(campera, 5, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO);
    }

    private void refrescar() {
        entityManager.flush();
        entityManager.clear();
    }
}
