package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteImportadoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores.ClienteBrevo;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoEstadoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa.SpringDataNotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.canales.CanalesDeEnvio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = "donatrack.notificaciones.reintentos.vigencia=PT0S")
@ActiveProfiles("test")
class VencimientoDeNotificacionesTest {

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
    void unAvisoQueNoPudoSalirEnSuVigenciaVenceYNoSeReintentaMas() {
        doThrow(new ResourceAccessException("Brevo no responde")).when(correo).enviar(any(), any(), any(), any());
        service.procesarDonanteImportado(new DonanteImportadoEvent(1L, "Ana Pérez", "EMAIL", "ana@example.com", "token"));

        assertEquals(0, service.reintentarPendientes());

        Notificacion vencida = repositorio.findAll().getFirst();
        assertEquals(TipoEstadoNotificacion.FALLIDA, vencida.getEstadoActual().getTipo());
        assertTrue(vencida.getEstadoActual().getDetalle().startsWith("Venció sin poder enviarse"));
        assertNull(vencida.getProximoIntento());
        verify(correo, times(1)).enviar(any(), any(), any(), any());
    }
}
