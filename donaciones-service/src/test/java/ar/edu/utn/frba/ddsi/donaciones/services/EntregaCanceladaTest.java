package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaCanceladaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaDevueltaEvent;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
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
import ar.edu.utn.frba.ddsi.donaciones.services.impl.SincronizacionConLogistica;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EntregaCanceladaTest {

    @Autowired
    private SincronizacionConLogistica sincronizacion;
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

    private Donacion lista;
    private Donacion enTraslado;
    private Donacion fallida;

    @BeforeEach
    void cargar() {
        Subcategoria camperas = subcategoriaRepository.save(
                new Subcategoria("Camperas", categoriaRepository.save(new Categoria("Ropa"))));
        Bien campera = bienRepository.save(new Bien("Campera de abrigo", camperas));
        Donante ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111888"), null, null, new ContactoEmail("ana.cancelada@example.com")));
        lista = donacionRepository.save(this.donacion(ana, camperas, campera));
        lista.asignar();
        lista.prepararParaEntregar();
        donacionRepository.save(lista);
        enTraslado = donacionRepository.save(this.donacion(ana, camperas, campera));
        enTraslado.asignar();
        enTraslado.prepararParaEntregar();
        enTraslado.iniciarTraslado();
        donacionRepository.save(enTraslado);
        fallida = donacionRepository.save(this.donacion(ana, camperas, campera));
        fallida.asignar();
        fallida.prepararParaEntregar();
        fallida.iniciarTraslado();
        fallida.marcarEntregaFallida("La entidad estaba cerrada");
        donacionRepository.save(fallida);
    }

    @Test
    void unaEntregaCanceladaDevuelveLasDonacionesALaAsignacionParaReplanificarlas() {
        sincronizacion.entregaCancelada(new EntregaCanceladaEvent("e1", List.of(lista.getId()), null, null));

        assertTrue(donacionRepository.findById(lista.getId()).orElseThrow().estaEn(EstadoDonacion.ASIGNACION_REALIZADA));
    }

    @Test
    void unaDonacionQueYaSalioNoVuelveAtras() {
        sincronizacion.entregaCancelada(new EntregaCanceladaEvent("e2", List.of(enTraslado.getId()), null, null));

        assertTrue(donacionRepository.findById(enTraslado.getId()).orElseThrow().estaEn(EstadoDonacion.EN_TRASLADO));
    }

    @Test
    void unaEntregaFallidaQueSeReprogramaVuelveALaAsignacionDeLaMismaEntidad() {
        sincronizacion.entregaCancelada(new EntregaCanceladaEvent("e3", List.of(fallida.getId()), "admin", "ADMIN"));

        Donacion reprogramada = donacionRepository.findById(fallida.getId()).orElseThrow();
        assertTrue(reprogramada.estaEn(EstadoDonacion.ASIGNACION_REALIZADA));
        assertEquals("admin", reprogramada.getEstadoActual().responsable());
    }

    @Test
    void unaEntregaFallidaQueVuelveADepositoPasaAEnDeposito() {
        sincronizacion.entregaDevuelta(new EntregaDevueltaEvent("e4", List.of(fallida.getId()), "La entidad estaba cerrada", "admin", "ADMIN"));

        assertTrue(donacionRepository.findById(fallida.getId()).orElseThrow().estaEn(EstadoDonacion.EN_DEPOSITO));
    }

    private Donacion donacion(Donante donante, Subcategoria camperas, Bien campera) {
        return new Donacion(donante, "Camperas", camperas,
                List.of(new BienDonado(campera, 5, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO);
    }
}
