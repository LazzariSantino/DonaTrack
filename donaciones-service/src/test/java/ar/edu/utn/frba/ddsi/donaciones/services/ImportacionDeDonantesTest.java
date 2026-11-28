package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.dto.importaciones.ImportacionCsvResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ImportacionDeDonantesTest {

    private static final String ENCABEZADO = "TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono\n";
    private static final String PADRON = ENCABEZADO
            + "HUMANA,DNI,40999101,Ana Importada,ana40999101@mail.com,+54 11 5181-9600\n"
            + "HUMANA,DNI,12345,Corto,corto@mail.com,\n"
            + "JURIDICA,CUIT,30-52235350-3,Santa Fe Industrial Fundación,santafe@mail.com,\n";

    @Autowired
    private DonanteService donanteService;

    @Autowired
    private DonanteRepository donanteRepository;

    @MockitoBean
    private DonacionesEventPublisher eventos;

    @MockitoBean
    private AuthClient authClient;

    @Test
    void alPedirlaQuedaEnCursoYEnLaCola() {
        ImportacionCsvResponse pedida = donanteService.importarDesdeCsv(csv());

        assertTrue(pedida.enCurso());
        assertEquals(3, pedida.totalDeFilas());
        assertEquals(0, pedida.filasProcesadas());
        verify(eventos).publicarImportacionPedida(pedida.id(), PADRON);
    }

    @Test
    void alProcesarlaQuedaElResultadoParaConsultarlo() {
        ImportacionCsvResponse pedida = donanteService.importarDesdeCsv(csv());

        donanteService.procesarImportacion(pedida.id(), PADRON);

        ImportacionCsvResponse terminada = donanteService.ultimaImportacion();
        assertFalse(terminada.enCurso());
        assertEquals(3, terminada.filasProcesadas());
        assertEquals(2, terminada.creados());
        assertEquals(1, terminada.errores());
        assertEquals("Fila 3 (corto@mail.com): el DNI tiene 5 dígitos y debería tener entre 7 y 8",
                terminada.detalleErrores().getFirst());
    }

    @Test
    void unPedidoRepetidoNoLaVuelveAProcesar() {
        ImportacionCsvResponse pedida = donanteService.importarDesdeCsv(csv());
        donanteService.procesarImportacion(pedida.id(), PADRON);

        donanteService.procesarImportacion(pedida.id(), PADRON);

        ImportacionCsvResponse terminada = donanteService.ultimaImportacion();
        assertEquals(2, terminada.creados());
        assertEquals(0, terminada.actualizados());
    }

    @Test
    void soloLosDonantesNuevosRecibenLaInvitacionACrearSuCuenta() {
        ImportacionCsvResponse primera = donanteService.importarDesdeCsv(csv());
        donanteService.procesarImportacion(primera.id(), PADRON);
        ImportacionCsvResponse segunda = donanteService.importarDesdeCsv(csv());
        donanteService.procesarImportacion(segunda.id(), PADRON);

        verify(eventos).publicarDonanteImportado(any(), eq("ana40999101@mail.com"));
        verify(eventos).publicarDonanteImportado(any(), eq("santafe@mail.com"));
        verify(eventos, times(2)).publicarDonanteImportado(any(), anyString());
    }

    @Test
    void unaPersonaQuedaConNombreYApellidoSeparados() {
        ImportacionCsvResponse pedida = donanteService.importarDesdeCsv(csv());

        donanteService.procesarImportacion(pedida.id(), PADRON);

        PersonaHumana ana = (PersonaHumana) donanteRepository.findByEmail("ana40999101@mail.com").orElseThrow();
        assertEquals("Ana", ana.getNombre());
        assertEquals("Importada", ana.getApellido());
    }

    @Test
    void siElCorreoYaEsDeOtroDocumentoLaFilaNoTocaANadieYQuedaInformada() {
        ImportacionCsvResponse primera = donanteService.importarDesdeCsv(csv());
        donanteService.procesarImportacion(primera.id(), PADRON);
        String otroDocumento = ENCABEZADO + "HUMANA,DNI,30111222,Ana Cambiada,ana40999101@mail.com,\n";

        ImportacionCsvResponse segunda = donanteService.importarDesdeCsv(csv(otroDocumento));
        donanteService.procesarImportacion(segunda.id(), otroDocumento);

        ImportacionCsvResponse terminada = donanteService.ultimaImportacion();
        assertEquals(0, terminada.creados());
        assertEquals(0, terminada.actualizados());
        assertEquals(1, terminada.errores());
        assertEquals("Fila 2 (ana40999101@mail.com): ese correo ya es de un donante con DNI 40999101 "
                + "y el archivo trae 30111222", terminada.detalleErrores().getFirst());
        PersonaHumana ana = (PersonaHumana) donanteRepository.findByEmail("ana40999101@mail.com").orElseThrow();
        assertEquals("Ana", ana.getNombre());
        assertEquals("Importada", ana.getApellido());
    }

    @Test
    void elMismoCorreoActualizaAunqueVengaEnMayusculas() {
        ImportacionCsvResponse primera = donanteService.importarDesdeCsv(csv());
        donanteService.procesarImportacion(primera.id(), PADRON);
        String enMayusculas = ENCABEZADO + "HUMANA,DNI,40999101,Ana María Importada,ANA40999101@MAIL.COM,\n";

        ImportacionCsvResponse segunda = donanteService.importarDesdeCsv(csv(enMayusculas));
        donanteService.procesarImportacion(segunda.id(), enMayusculas);

        assertEquals(1, donanteService.ultimaImportacion().actualizados());
        PersonaHumana ana = (PersonaHumana) donanteRepository.findByEmail("ana40999101@mail.com").orElseThrow();
        assertEquals("Ana María", ana.getNombre());
    }

    @Test
    void unCorreoNuevoConUnDniQueYaExisteEsOtraPersona() {
        ImportacionCsvResponse primera = donanteService.importarDesdeCsv(csv());
        donanteService.procesarImportacion(primera.id(), PADRON);
        String mismoDni = ENCABEZADO + "HUMANA,DNI,40999101,Otra Persona,otra40999101@mail.com,\n";

        ImportacionCsvResponse segunda = donanteService.importarDesdeCsv(csv(mismoDni));
        donanteService.procesarImportacion(segunda.id(), mismoDni);

        assertEquals(1, donanteService.ultimaImportacion().creados());
        assertTrue(donanteRepository.findByEmail("otra40999101@mail.com").isPresent());
        assertTrue(donanteRepository.findByEmail("ana40999101@mail.com").isPresent());
    }

    @Test
    void unDonanteQueYaEstabaYNuncaFueInvitadoRecibeSuInvitacion() {
        this.importarElPadron();
        this.olvidarLaInvitacionDeAna(null);
        clearInvocations(eventos);

        this.importarElPadron();

        verify(eventos).publicarDonanteImportado(any(), eq("ana40999101@mail.com"));
        verify(eventos, times(1)).publicarDonanteImportado(any(), anyString());
    }

    @Test
    void unDonanteQueYaTieneCuentaNoVuelveASerInvitado() {
        this.importarElPadron();
        this.olvidarLaInvitacionDeAna(null);
        when(authClient.tieneCuenta("ana40999101@mail.com")).thenReturn(true);
        clearInvocations(eventos);

        this.importarElPadron();

        verify(eventos, never()).publicarDonanteImportado(any(), anyString());
    }

    @Test
    void siLaInvitacionVencioSeLeMandaOtra() {
        this.importarElPadron();
        this.olvidarLaInvitacionDeAna(LocalDateTime.now().minusDays(31));
        clearInvocations(eventos);

        this.importarElPadron();

        verify(eventos).publicarDonanteImportado(any(), eq("ana40999101@mail.com"));
    }

    @Test
    void elAdminPuedeInvitarAUnDonanteQueTodaviaNoFueInvitado() {
        this.importarElPadron();
        Long id = this.olvidarLaInvitacionDeAna(null);
        clearInvocations(eventos);

        donanteService.invitar(id);
        donanteService.invitar(id);

        verify(eventos, times(1)).publicarDonanteImportado(any(), eq("ana40999101@mail.com"));
    }

    private void importarElPadron() {
        ImportacionCsvResponse pedida = donanteService.importarDesdeCsv(csv());
        donanteService.procesarImportacion(pedida.id(), PADRON);
    }

    private Long olvidarLaInvitacionDeAna(LocalDateTime cuando) {
        Donante ana = donanteRepository.findByEmail("ana40999101@mail.com").orElseThrow();
        ana.registrarInvitacion(cuando);
        return donanteRepository.save(ana).getId();
    }

    private static MockMultipartFile csv() {
        return csv(PADRON);
    }

    private static MockMultipartFile csv(String contenido) {
        return new MockMultipartFile("archivo", "padron.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));
    }
}
