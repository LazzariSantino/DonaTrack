package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.events.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.mockito.Mockito.verify;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoCreateDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.CargaDonacionCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Durable;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Perecedero;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Flujo 3: el admin carga en un solo formulario un lote variado y el sistema lo divide en
// donaciones por subcategoría, estado y vencimiento, todas en depósito.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RecepcionYSegmentacionTest {

    private static final String VENCE_FIDEOS = LocalDate.now().plusMonths(8).toString();
    private static final String VENCE_LATAS = LocalDate.now().plusYears(2).toString();

    @MockitoSpyBean
    private DonacionesEventPublisher eventos;
    @Autowired
    private DonacionService donacionService;
    @Autowired
    private DonanteService donanteService;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private DonacionRepository donacionRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubcategoriaRepository subcategoriaRepository;

    private Donante ana;
    private Subcategoria sillas;
    private Subcategoria mesas;
    private Subcategoria fideos;
    private Subcategoria conservas;

    @BeforeEach
    void cargar() {
        Categoria muebles = categoriaRepository.save(new Categoria("Muebles", new Durable()));
        Categoria alimentos = categoriaRepository.save(new Categoria("Alimentos", new Perecedero()));
        sillas = subcategoriaRepository.save(new Subcategoria("Sillas", muebles));
        mesas = subcategoriaRepository.save(new Subcategoria("Mesas", muebles));
        fideos = subcategoriaRepository.save(new Subcategoria("Fideos secos", alimentos));
        conservas = subcategoriaRepository.save(new Subcategoria("Conservas", alimentos));
        ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111222"), null, null, new ContactoEmail("ana@example.com")));
    }

    @Test
    void divideElLotePorSubcategoriaEstadoYVencimiento() {
        List<DonacionResponse> donaciones = donacionService.create(new CargaDonacionCreateRequest(ana.getId(),
                "Recepción en depósito", List.of(
                        bien("Sillas de madera", sillas, 6, "USADO", null, "/subidas/bienes/silla.jpg"),
                        bien("Sillas plásticas", sillas, 4, "USADO", null, null),
                        bien("Sillas de madera", sillas, 2, "NUEVO", null, null),
                        bien("Mesa de comedor", mesas, 1, "NUEVO", null, null),
                        bien("Paquetes de fideos de 500 g", fideos, 100, null, VENCE_FIDEOS, null),
                        bien("Latas de arvejas", conservas, 50, null, VENCE_LATAS, null)),
                null));

        assertEquals(5, donaciones.size());
        assertTrue(donaciones.stream().allMatch(d -> "EN_DEPOSITO".equals(d.estadoDonacion())));

        DonacionResponse sillasUsadas = this.laDe(donaciones, "Sillas", "USADO");
        assertEquals(2, sillasUsadas.bienes().size());
        assertEquals("Sillas de madera, Sillas plásticas", sillasUsadas.descripcion());
        assertEquals("/subidas/bienes/silla.jpg", sillasUsadas.bienes().stream()
                .filter(b -> "Sillas de madera".equals(b.descripcion()))
                .map(BienDonadoResponse::foto).findFirst().orElse(null));

        assertEquals(1, this.laDe(donaciones, "Sillas", "NUEVO").bienes().size());
        assertEquals("Mesa de comedor", this.laDe(donaciones, "Mesas", "NUEVO").descripcion());
        assertEquals(LocalDate.parse(VENCE_LATAS), donaciones.stream()
                .filter(d -> "Conservas".equals(d.subcategoria())).findFirst().orElseThrow().fechaDeVencimiento());
    }

    @Test
    void elLoteDelFlujoTresQuedaEnCuatroDonacionesEnDeposito() {
        List<DonacionResponse> donaciones = donacionService.create(new CargaDonacionCreateRequest(ana.getId(),
                "Recepción en depósito", List.of(
                        bien("Sillas", sillas, 6, "USADO", null, null),
                        bien("Mesa", mesas, 1, "NUEVO", null, "/subidas/bienes/mesa.jpg"),
                        bien("Paquetes de fideos secos", fideos, 100, null, VENCE_FIDEOS, null),
                        bien("Latas de conserva", conservas, 50, null, VENCE_LATAS, null)),
                null));

        assertEquals(4, donaciones.size());
        assertTrue(donaciones.stream().allMatch(d -> "EN_DEPOSITO".equals(d.estadoDonacion())));
        assertTrue(donaciones.stream().allMatch(d -> ana.getId().equals(d.donanteId())));

        DonacionResponse lasSillas = this.laDe(donaciones, "Sillas", "USADO");
        assertEquals(6, lasSillas.bienes().getFirst().cantidad());
        assertNull(lasSillas.fechaDeVencimiento());

        DonacionResponse laMesa = this.laDe(donaciones, "Mesas", "NUEVO");
        assertEquals(1, laMesa.bienes().getFirst().cantidad());
        assertEquals("/subidas/bienes/mesa.jpg", laMesa.bienes().getFirst().foto());

        DonacionResponse losFideos = this.laDeSubcategoria(donaciones, "Fideos secos");
        assertEquals(100, losFideos.bienes().getFirst().cantidad());
        assertEquals(LocalDate.parse(VENCE_FIDEOS), losFideos.fechaDeVencimiento());
        assertNull(losFideos.estadoFisico());

        DonacionResponse lasLatas = this.laDeSubcategoria(donaciones, "Conservas");
        assertEquals(50, lasLatas.bienes().getFirst().cantidad());
        assertEquals(LocalDate.parse(VENCE_LATAS), lasLatas.fechaDeVencimiento());
    }

    @Test
    void elDonanteSeEnteraDelDetalleDelLoteYDeEnCuantasDonacionesQuedo() {
        donacionService.create(new CargaDonacionCreateRequest(ana.getId(), "Recepción en depósito", List.of(
                bien("Sillas", sillas, 6, "USADO", null, null),
                bien("Mesa", mesas, 1, "NUEVO", null, null),
                bien("Paquetes de fideos secos", fideos, 100, null, VENCE_FIDEOS, null),
                new BienDonadoCreateDTO("Arvejas", conservas.getId(), 2.5, "KILOGRAMOS", null, VENCE_LATAS, null)),
                null));

        ArgumentCaptor<CargaDonacionRegistradaEvent> evento = ArgumentCaptor.forClass(CargaDonacionRegistradaEvent.class);
        verify(eventos).publicarCargaRegistrada(evento.capture());
        assertEquals(List.of("6 unidades de Sillas (usado)", "1 unidad de Mesa (nuevo)",
                "100 unidades de Paquetes de fideos secos", "2,5 kg de Arvejas"), evento.getValue().detalleDeBienes());
        assertEquals(4, evento.getValue().cantidadDeDonaciones());
        assertEquals("ana@example.com", evento.getValue().contactoDonante());
    }

    @Test
    void unAlimentoVencidoSeRechazaIndicandoElBienYElCampo() {
        BusinessException error = assertThrows(BusinessException.class, () -> donacionService.create(
                new CargaDonacionCreateRequest(ana.getId(), "Recepción en depósito", List.of(
                        bien("Sillas de madera", sillas, 6, "USADO", null, null),
                        bien("Paquetes de fideos", fideos, 10, null, LocalDate.now().minusDays(1).toString(), null)),
                        null)));

        assertEquals("bienes[1].fechaVencimiento", error.getCampo());
        assertTrue(error.getMessage().contains("ya pasó"));
        assertTrue(donacionRepository.findAll().isEmpty());
    }

    @Test
    void unaDonacionNoSeBorraYLaPersonaDonanteConDonacionesSeDaDeBajaSinPerderlas() {
        DonacionResponse donacion = donacionService.create(new CargaDonacionCreateRequest(ana.getId(),
                "Recepción en depósito", List.of(bien("Sillas de madera", sillas, 6, "USADO", null, null)), null))
                .getFirst();

        assertThrows(ConflictException.class, () -> donacionService.deleteById(donacion.donacionId()));
        donanteService.deleteById(ana.getId());
        assertThrows(ResourceNotFoundException.class, () -> donanteService.findById(ana.getId()));
        assertEquals("EN_DEPOSITO", donacionService.findById(donacion.donacionId()).estadoDonacion());
        assertEquals(ana.getId(), donacionService.findById(donacion.donacionId()).donanteId());
    }

    private DonacionResponse laDe(List<DonacionResponse> donaciones, String subcategoria, String estado) {
        return donaciones.stream()
                .filter(d -> subcategoria.equals(d.subcategoria()) && estado.equals(d.estadoFisico()))
                .findFirst().orElseThrow();
    }

    private DonacionResponse laDeSubcategoria(List<DonacionResponse> donaciones, String subcategoria) {
        return donaciones.stream().filter(d -> subcategoria.equals(d.subcategoria())).findFirst().orElseThrow();
    }

    private static BienDonadoCreateDTO bien(String descripcion, Subcategoria subcategoria, double cantidad,
                                            String estado, String vencimiento, String foto) {
        return new BienDonadoCreateDTO(descripcion, subcategoria.getId(), cantidad, "UNIDADES", estado, vencimiento, foto);
    }
}
