package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PortadaTest {

    @Autowired
    private PortadaService portadaService;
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

    @MockitoBean
    private DonacionesEventPublisher eventos;

    private Donacion entregada;
    private Donacion enDeposito;

    @BeforeEach
    void cargar() {
        Subcategoria camperas = subcategoriaRepository.save(
                new Subcategoria("Camperas", categoriaRepository.save(new Categoria("Ropa"))));
        Bien campera = bienRepository.save(new Bien("Campera de abrigo", camperas));
        Donante ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111222"), null, null, new ContactoEmail("ana@example.com")));
        entregada = new Donacion(ana, "Camperas", camperas,
                List.of(new BienDonado(campera, 5, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO);
        entregada.asignar();
        entregada.prepararParaEntregar();
        entregada.iniciarTraslado();
        entregada.confirmarEntrega();
        entregada = donacionRepository.save(entregada);
        enDeposito = donacionRepository.save(new Donacion(ana, "Camperas", camperas,
                List.of(new BienDonado(campera, 3, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO));
    }

    @Test
    void elAdminDestacaUnaEntregaYQuedaUnaCopiaFijaParaLaPortada() {
        DestacadoResponse destacado = portadaService.destacar(pedido(entregada.getId()));

        assertEquals("Camperas", destacado.titulo());
        assertEquals("/subidas/portada/camperas.jpg", destacado.foto());
        assertEquals(List.of(destacado.id()), portadaService.destacados()
                .stream().map(DestacadoResponse::id).toList());
    }

    @Test
    void soloSeDestacaLoQueYaSeEntrego() {
        assertThrows(BusinessException.class, () -> portadaService.destacar(pedido(enDeposito.getId())));
    }

    @Test
    void unaEntregaNoSeDestacaDosVeces() {
        portadaService.destacar(pedido(entregada.getId()));

        assertThrows(ConflictException.class, () -> portadaService.destacar(pedido(entregada.getId())));
    }

    @Test
    void alQuitarloDejaDeAparecerYDevuelveLaFotoParaBorrarla() {
        DestacadoResponse destacado = portadaService.destacar(pedido(entregada.getId()));

        DestacadoResponse quitado = portadaService.quitar(destacado.id());

        assertEquals("/subidas/portada/camperas.jpg", quitado.foto());
        assertTrue(portadaService.destacados().isEmpty());
    }

    private static DestacadoRequest pedido(Long donacionId) {
        return new DestacadoRequest(donacionId, "Camperas", "Se entregaron 5 unidades al Comedor Los Peques.",
                "Barracas", "/subidas/portada/camperas.jpg");
    }
}
