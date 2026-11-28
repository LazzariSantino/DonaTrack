package ar.edu.utn.frba.ddsi.donaciones.mensajeria;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeEntrada;
import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeSalida;
import ar.edu.utn.frba.ddsi.common.mensajeria.ColaDeEventos;
import ar.edu.utn.frba.ddsi.common.mensajeria.EstadoDelMensajeEntrante;
import ar.edu.utn.frba.ddsi.common.mensajeria.MensajeDeEvento;
import ar.edu.utn.frba.ddsi.common.mensajeria.ProcesadorDeEntrada;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaFallidaEvent;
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
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mensajeria.MensajeEntranteDeDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mensajeria.MensajeSalienteDeDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import ar.edu.utn.frba.ddsi.donaciones.services.impl.SincronizacionConLogistica;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MensajeriaConfiableTest {

    @Autowired
    private BandejaDeSalida<MensajeSalienteDeDonaciones> bandejaDeSalida;
    @Autowired
    private BandejaDeEntrada<MensajeEntranteDeDonaciones> bandejaDeEntrada;
    @Autowired
    private ProcesadorDeEntrada procesadorDeEntrada;
    @Autowired
    private SincronizacionConLogistica sincronizacion;
    @Autowired
    private MessageConverter conversor;
    @Autowired
    private DonanteService donanteService;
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

    private EntidadBeneficiaria comedor;
    private Donacion enTraslado;

    @BeforeEach
    void cargar() {
        Subcategoria camperas = subcategoriaRepository.save(
                new Subcategoria("Camperas", categoriaRepository.save(new Categoria("Ropa"))));
        Donante ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111999"), null, null, new ContactoEmail("ana.outbox@example.com")));
        comedor = entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO, "Comedor Outbox",
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"), new ContactoEmail("outbox@example.com")));
        Bien campera = bienRepository.save(new Bien("Campera de abrigo", camperas));
        enTraslado = donacionRepository.save(new Donacion(ana, "Camperas", camperas,
                List.of(new BienDonado(campera, 5, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO));
        Necesidad abrigo = new Necesidad("Abrigo", camperas, 10, Unidad.UNIDADES, comedor);
        abrigo.agregarAsignacion(enTraslado);
        necesidadRepository.save(abrigo);
        enTraslado.asignar();
        enTraslado.prepararParaEntregar();
        enTraslado.iniciarTraslado();
        donacionRepository.save(enTraslado);
    }

    @Test
    void sinRabbitLaImportacionSeAceptaYElPedidoEsperaEnLaBandejaDeSalida() {
        donanteService.importarDesdeCsv(new MockMultipartFile("archivo", "padron.csv", "text/csv",
                ("TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono\n"
                        + "HUMANA,DNI,40999555,Eva Outbox,eva40999555@mail.com,\n").getBytes(StandardCharsets.UTF_8)));

        assertTrue(this.pendientesCon("donantes.importacion-pedida") > 0);
    }

    @Test
    void unaEntregaExitosaRepetidaSeAplicaUnaSolaVez() {
        EntregaExitosaEvent evento = new EntregaExitosaEvent("e1", comedor.getId(), List.of(enTraslado.getId()), null, null);

        sincronizacion.entregaExitosa(evento);
        sincronizacion.entregaExitosa(evento);

        assertTrue(donacionRepository.findById(enTraslado.getId()).orElseThrow().estaEn(EstadoDonacion.ENTREGADA));
        assertEquals(1, this.pendientesCon("donacion.recibida"));
    }

    @Test
    void elInboxDescartaUnMensajeQueYaRecibio() {
        Message mensaje = this.mensajeDeLogistica(ColaDeEventos.DONACIONES_ENTREGA_FALLIDA,
                new EntregaFallidaEvent("e2", comedor.getId(), List.of(enTraslado.getId()), "Sede cerrada", null, null));

        assertTrue(bandejaDeEntrada.registrar(mensaje));
        assertFalse(bandejaDeEntrada.registrar(mensaje));
    }

    @Test
    void elWorkerAplicaElEventoGuardadoYLoMarcaProcesado() {
        bandejaDeEntrada.registrar(this.mensajeDeLogistica(ColaDeEventos.DONACIONES_ENTREGA_FALLIDA,
                new EntregaFallidaEvent("e3", comedor.getId(), List.of(enTraslado.getId()), "Sede cerrada",
                        "comedor@example.com", "ENTIDAD")));

        procesadorDeEntrada.procesarPendientes();

        Donacion fallida = donacionRepository.findById(enTraslado.getId()).orElseThrow();
        assertTrue(fallida.estaEn(EstadoDonacion.ENTREGA_FALLIDA));
        assertEquals("comedor@example.com", fallida.getEstadoActual().responsable());
        assertEquals("ENTIDAD", fallida.getEstadoActual().rolDelResponsable());
        assertEquals(0, bandejaDeEntrada.cantidadEn(EstadoDelMensajeEntrante.PENDIENTE));
        assertEquals(1, bandejaDeEntrada.cantidadEn(EstadoDelMensajeEntrante.PROCESADO));
    }

    private long pendientesCon(String routingKey) {
        return bandejaDeSalida.pendientes(1000).stream().filter(m -> m.routingKey().equals(routingKey)).count();
    }

    private Message mensajeDeLogistica(ColaDeEventos cola, Object evento) {
        Message mensaje = MensajeDeEvento.de(cola.routingKey(), evento, conversor).comoMensaje();
        mensaje.getMessageProperties().setConsumerQueue(cola.nombre());
        return mensaje;
    }
}
