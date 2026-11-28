package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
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
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// Flujo 6: la entidad confirma la recepción de lo que le llevó el camión, y sólo eso.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RecepcionDeDonacionesTest {

    @Autowired
    private EntidadBeneficiariaService entidadService;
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

    @MockitoBean
    private DonacionesEventPublisher eventos;

    private EntidadBeneficiaria comedor;
    private EntidadBeneficiaria hogar;
    private Donacion enTrasladoAlComedor;

    @BeforeEach
    void cargar() {
        Subcategoria camperas = subcategoriaRepository.save(
                new Subcategoria("Camperas", categoriaRepository.save(new Categoria("Ropa"))));
        Donante ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111222"), null, null, new ContactoEmail("ana@example.com")));
        comedor = entidad("Comedor Los Peques", "peques@example.com");
        hogar = entidad("Hogar San José", "hogar@example.com");

        Bien campera = bienRepository.save(new Bien("Campera de abrigo", camperas));
        enTrasladoAlComedor = donacionRepository.save(new Donacion(ana, "Camperas", camperas,
                List.of(new BienDonado(campera, 5, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO));
        Necesidad abrigo = new Necesidad("Abrigo", camperas, 10, Unidad.UNIDADES, comedor);
        abrigo.agregarAsignacion(enTrasladoAlComedor);
        necesidadRepository.save(abrigo);
        enTrasladoAlComedor.asignar();
        enTrasladoAlComedor.prepararParaEntregar();
        enTrasladoAlComedor.iniciarTraslado();
        donacionRepository.save(enTrasladoAlComedor);
    }

    @Test
    void laEntidadDestinoConfirmaYLaDonacionQuedaEntregada() {
        entidadService.recibirDonacion(comedor.getId(), enTrasladoAlComedor.getId());

        assertTrue(donacionRepository.findById(enTrasladoAlComedor.getId()).orElseThrow().estaEn(EstadoDonacion.ENTREGADA));
        verify(eventos).publicarDonacionRecibida(any());
    }

    @Test
    void otraEntidadNoPuedeConfirmarUnaDonacionQueNoLeAsignaron() {
        assertThrows(ResourceNotFoundException.class,
                () -> entidadService.recibirDonacion(hogar.getId(), enTrasladoAlComedor.getId()));

        assertTrue(donacionRepository.findById(enTrasladoAlComedor.getId()).orElseThrow().estaEn(EstadoDonacion.EN_TRASLADO));
        verify(eventos, never()).publicarDonacionRecibida(any());
    }

    private EntidadBeneficiaria entidad(String razonSocial, String email) {
        return entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO, razonSocial,
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"), new ContactoEmail(email)));
    }
}
