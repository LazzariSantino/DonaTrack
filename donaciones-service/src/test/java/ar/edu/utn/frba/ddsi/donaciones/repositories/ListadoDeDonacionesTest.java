package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// El filtrado, la paginación y los conteos los resuelve la base.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ListadoDeDonacionesTest {

    private static final PageRequest DE_A_DOS = PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "id"));

    @Autowired
    private DonacionRepository donacionRepository;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubcategoriaRepository subcategoriaRepository;
    @Autowired
    private BienRepository bienRepository;
    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private NecesidadRepository necesidadRepository;

    private Donante ana;
    private Donante beto;
    private EntidadBeneficiaria comedor;
    private Donacion entregadaDeAna;

    @BeforeEach
    void cargar() {
        Subcategoria arroz = subcategoria("Alimentos", "Arroz");
        Subcategoria camperas = subcategoria("Ropa", "Camperas");
        ana = donanteRepository.save(persona("Ana", "Suárez", "30111222"));
        beto = donanteRepository.save(persona("Beto", "López", "30111333"));
        comedor = entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO,
                "Comedor Los Peques", new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"),
                new ContactoEmail("peques@example.com")));

        donacion(ana, arroz, LocalDate.now().minusDays(1));
        donacion(ana, arroz, LocalDate.now().plusDays(3));
        entregadaDeAna = donacion(ana, camperas, null);
        donacion(beto, camperas, null);

        Necesidad abrigo = new Necesidad("Abrigo", camperas, 10, Unidad.UNIDADES, comedor);
        abrigo.agregarAsignacion(entregadaDeAna);
        necesidadRepository.save(abrigo);
        entregadaDeAna.asignar();
        entregadaDeAna.prepararParaEntregar();
        entregadaDeAna.iniciarTraslado();
        entregadaDeAna.confirmarEntrega();
        donacionRepository.save(entregadaDeAna);
    }

    @Test
    void paginaYCuentaElTotal() {
        Page<Donacion> primera = donacionRepository.buscar(FiltroDonaciones.ninguno(), DE_A_DOS);

        assertEquals(2, primera.getContent().size());
        assertEquals(4, primera.getTotalElements());
        assertEquals(2, primera.getTotalPages());
    }

    @Test
    void filtraPorEstadoCategoriaYAlcance() {
        FiltroDonaciones entregadas = new FiltroDonaciones(List.of(EstadoDonacion.ENTREGADA), null, null, null, null, null, null, null, null, null);
        assertEquals(List.of(entregadaDeAna.getId()), ids(entregadas));

        FiltroDonaciones alimentos = new FiltroDonaciones(null, List.of("Alimentos"), null, null, null, null, null, null, null, null);
        assertEquals(2, ids(alimentos).size());

        assertEquals(3, ids(FiltroDonaciones.ninguno().delDonante(ana.getId())).size());
        assertEquals(List.of(entregadaDeAna.getId()), ids(FiltroDonaciones.ninguno().deLaEntidad(comedor.getId())));

        FiltroDonaciones sinAsignar = new FiltroDonaciones(List.of(EstadoDonacion.EN_DEPOSITO), null, null, false, null, null, null, null, null, null);
        assertEquals(3, ids(sinAsignar).size());
    }

    @Test
    void buscaPorCodigoOPorNombreDelDonante() {
        FiltroDonaciones porNombre = new FiltroDonaciones(null, null, null, null, null, "beto lóp", null, null, null, null);
        assertEquals(1, ids(porNombre).size());

        FiltroDonaciones porCodigo = new FiltroDonaciones(null, null, null, null, null,
                "DON-" + entregadaDeAna.getId(), null, null, null, null);
        assertEquals(List.of(entregadaDeAna.getId()), ids(porCodigo));
    }

    @Test
    void resumeSinTraerLasDonaciones() {
        ResumenDonaciones deAna = donacionRepository.resumir(FiltroDonaciones.ninguno().delDonante(ana.getId()));

        assertEquals(3, deAna.total());
        assertEquals(2L, deAna.porEstado().get("EN_DEPOSITO"));
        assertEquals(1L, deAna.porEstado().get("ENTREGADA"));
        assertEquals(2L, deAna.porCategoria().get("Alimentos"));
        assertEquals(1L, deAna.porSubcategoria().get("Camperas"));
        assertEquals(2, deAna.sinAsignar());
        assertEquals(1, deAna.entidadesAlcanzadas());
        assertEquals(1, deAna.vencidas());
        assertEquals(1, deAna.porVencer());
        assertEquals(15.0, deAna.cantidadDeBienes());
        assertEquals(3L, deAna.altasPorMes().values().stream().mapToLong(Long::longValue).sum());

        assertEquals(4, donacionRepository.resumir(FiltroDonaciones.ninguno()).total());
        assertEquals(1, donacionRepository.resumir(FiltroDonaciones.ninguno().deLaEntidad(comedor.getId())).total());
    }

    @Test
    void lasEntidadesAlcanzadasSonSoloLasQueRecibieronUnaEntrega() {
        EntidadBeneficiaria hogar = entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO,
                "Hogar San José", new Direccion("Belgrano", 200, null, null, "CABA", "CABA", "1000"),
                new ContactoEmail("hogar@example.com")));
        Subcategoria arroz = subcategoriaRepository.findAll().stream()
                .filter(s -> s.getNombre().equals("Arroz")).findFirst().orElseThrow();
        Donacion fallida = donacion(ana, arroz, null);
        Necesidad alimentos = new Necesidad("Alimentos", arroz, 10, Unidad.UNIDADES, hogar);
        alimentos.agregarAsignacion(fallida);
        necesidadRepository.save(alimentos);
        fallida.asignar();
        fallida.prepararParaEntregar();
        fallida.iniciarTraslado();
        fallida.marcarEntregaFallida("No había nadie para recibirla");
        donacionRepository.save(fallida);

        assertEquals(1, donacionRepository.resumir(FiltroDonaciones.ninguno().delDonante(ana.getId())).entidadesAlcanzadas());
    }

    @Test
    void cuentaLasCargasAunqueSeSegmentenEnVariasDonaciones() {
        Subcategoria leche = subcategoria("Lácteos", "Leche");
        Subcategoria mantas = subcategoria("Abrigo", "Mantas");
        BienDonado deLeche = new BienDonado(bienRepository.save(new Bien("Leche", leche)), 4, Unidad.UNIDADES,
                EstadoBien.NUEVO, null, null);
        BienDonado deMantas = new BienDonado(bienRepository.save(new Bien("Mantas", mantas)), 2, Unidad.UNIDADES,
                EstadoBien.NUEVO, null, null);
        CargaDonacion carga = new CargaDonacion(beto, "Leche y mantas");
        carga.agregarBienes(deLeche, deMantas);
        donacionRepository.saveCargaDonacion(carga);
        donacionRepository.save(new Donacion(beto, "Leche", leche, List.of(deLeche), null, EstadoBien.NUEVO));
        donacionRepository.save(new Donacion(beto, "Mantas", mantas, List.of(deMantas), null, EstadoBien.NUEVO));

        ResumenDonaciones deBeto = donacionRepository.resumir(FiltroDonaciones.ninguno().delDonante(beto.getId()));

        assertEquals(3, deBeto.total());
        assertEquals(1, deBeto.cargas());
    }

    private List<Long> ids(FiltroDonaciones filtro) {
        return donacionRepository.buscar(filtro, PageRequest.of(0, 20)).map(Donacion::getId).getContent();
    }

    private Subcategoria subcategoria(String categoria, String nombre) {
        return subcategoriaRepository.save(new Subcategoria(nombre, categoriaRepository.save(new Categoria(categoria))));
    }

    private static PersonaHumana persona(String nombre, String apellido, String dni) {
        return new PersonaHumana(nombre, apellido, null, new Documento(TipoDocumento.DNI, dni), null, null,
                new ContactoEmail(nombre.toLowerCase() + "@example.com"));
    }

    private Donacion donacion(Donante donante, Subcategoria subcategoria, LocalDate vencimiento) {
        Bien bien = bienRepository.save(new Bien("Bien de " + subcategoria.getNombre(), subcategoria));
        return donacionRepository.save(new Donacion(donante, "Donación de " + subcategoria.getNombre(), subcategoria,
                List.of(new BienDonado(bien, 5, Unidad.UNIDADES, EstadoBien.NUEVO, vencimiento, null)),
                vencimiento, EstadoBien.NUEVO));
    }
}
