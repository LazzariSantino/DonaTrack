package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteImportadoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores.ClienteBrevo;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoEstadoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa.SpringDataNotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.canales.CanalesDeEnvio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class ReintentoDeNotificacionesTest {

    @Autowired
    private NotificacionService service;

    @Autowired
    private SpringDataNotificacionRepository repositorio;

    @Autowired
    private CanalesDeEnvio canales;

    @MockitoBean
    private ClienteBrevo correo;

    @BeforeEach
    void limpiar() {
        repositorio.deleteAll();
        canales.reiniciar();
    }

    @Test
    void unaInvitacionQueFallaPorElCanalSaleEnElReintento() {
        doThrow(new ResourceAccessException("Brevo no responde"))
                .doNothing()
                .when(correo).enviar(any(), any(), any(), any());
        service.procesarDonanteImportado(invitacion(1));

        assertEquals(1, service.reintentarPendientes());

        Notificacion enviada = repositorio.findAll().getFirst();
        assertEquals(TipoEstadoNotificacion.COMPLETADA, enviada.getEstadoActual().getTipo());
        assertEquals(2, enviada.intentosHechos());
        assertNull(enviada.getProximoIntento());
    }

    @Test
    void conElCanalCaidoSeDejaDeIntentarYAdministracionRecibeUnSoloAviso() {
        doThrow(new ResourceAccessException("Brevo no responde")).when(correo).enviar(any(), any(), any(), any());

        this.invitarADiez();

        verify(correo, times(4)).enviar(any(), any(), any(), any());
        assertEquals("OPEN", canales.estados().get("EMAIL"));
        assertTrue(this.invitaciones().stream().allMatch(n -> n.getProximoIntento() != null));
        List<Notificacion> avisos = this.avisosDelCanal();
        assertEquals(1, avisos.size());
        assertTrue(avisos.getFirst().getMensaje().startsWith("El envío por EMAIL no está funcionando"));
    }

    @Test
    void cuandoElCanalVuelveSalenLosPendientesYAdministracionSabeQueVolvio() throws InterruptedException {
        doThrow(new ResourceAccessException("Brevo no responde")).when(correo).enviar(any(), any(), any(), any());
        this.invitarADiez();
        doNothing().when(correo).enviar(any(), any(), any(), any());
        Thread.sleep(300);

        assertEquals(10, service.reintentarPendientes());

        assertEquals("CLOSED", canales.estados().get("EMAIL"));
        assertTrue(this.invitaciones().stream()
                .allMatch(n -> n.getEstadoActual().getTipo() == TipoEstadoNotificacion.COMPLETADA));
        List<Notificacion> avisos = this.avisosDelCanal();
        assertEquals(2, avisos.size());
        assertTrue(avisos.getLast().getMensaje().startsWith("El envío por EMAIL volvió a funcionar"));
    }

    @Test
    void unDestinatarioInvalidoFallaEnseguidaSinReintentosNiCortarElCanal() {
        doThrow(HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "Bad Request", HttpHeaders.EMPTY,
                "{\"code\":\"invalid_parameter\",\"message\":\"email is not valid in to\"}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8))
                .when(correo).enviar(any(), any(), any(), any());

        IntStream.rangeClosed(1, 5).forEach(i ->
                assertThrows(BusinessException.class, () -> service.procesarDonanteImportado(invitacion(i))));

        assertEquals("CLOSED", canales.estados().get("EMAIL"));
        assertTrue(this.invitaciones().stream().allMatch(n -> n.getProximoIntento() == null
                && n.getEstadoActual().getTipo() == TipoEstadoNotificacion.FALLIDA));
        assertEquals(0, service.reintentarPendientes());
        assertTrue(this.avisosDelCanal().isEmpty());
    }

    private void invitarADiez() {
        IntStream.rangeClosed(1, 10).forEach(i -> service.procesarDonanteImportado(invitacion(i)));
        assertNotNull(canales.estados().get("EMAIL"));
    }

    private List<Notificacion> invitaciones() {
        return repositorio.findAll().stream().filter(n -> n.getMotivo() == MotivoNotificacion.INVITACION).toList();
    }

    private List<Notificacion> avisosDelCanal() {
        return repositorio.findAll().stream().filter(n -> n.getMotivo() == MotivoNotificacion.CANAL_DE_ENVIO).toList();
    }

    private static DonanteImportadoEvent invitacion(int numero) {
        return new DonanteImportadoEvent((long) numero, "Persona " + numero, "EMAIL",
                "persona" + numero + "@example.com", "token-" + numero);
    }
}
