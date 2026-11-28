package ar.edu.utn.frba.ddsi.notificaciones.events;

import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CargaRegistradaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonacionAsignadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.MisionCompletadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class NotificacionListenerTest {

    private final NotificacionService service = mock(NotificacionService.class);
    private final NotificacionListener listener = new NotificacionListener(service);

    private final DonacionAsignadaEvent asignada = new DonacionAsignadaEvent(10L, 2L, 7L, "Merendero Los Peques",
            "Sillas", "EMAIL", "", "EMAIL", "peques@example.com", LocalDateTime.now(), List.of());

    @Test
    void unaAsignacionAvisaAlDonanteYALaEntidad() {
        listener.onDonacionAsignada(asignada);

        verify(service).procesarDonacionAsignada(asignada, false);
        verify(service).procesarDonacionAsignada(asignada, true);
    }

    @Test
    void siFallaElAvisoAlDonanteLaEntidadIgualSeEntera() {
        doThrow(new BusinessException("El destino de contacto es obligatorio"))
                .when(service).procesarDonacionAsignada(any(), eq(false));

        assertDoesNotThrow(() -> listener.onDonacionAsignada(asignada));

        verify(service).procesarDonacionAsignada(asignada, true);
    }

    @Test
    void losEventosSinIdentificadorSeDescartan() {
        listener.onDonacionAsignada(null);
        listener.onDonacionAsignada(new DonacionAsignadaEvent(null, 2L, 7L, null, null, null, null, null, null, null, null));
        listener.onRutaIniciada(new RutaIniciadaEvent(null, "camion-1", List.of(), List.of(), List.of()));
        listener.onEntregaExitosa(new EntregaExitosaEvent(null, 2L, List.of(10L), null, null, null));
        listener.onEntregaFallida(new EntregaFallidaEvent(null, 2L, List.of(10L), "Cerrado", null));
        listener.onMisionCompletada(null);
        listener.onCargaRegistrada(null);
        listener.onCargaRegistrada(new CargaRegistradaEvent(9L, null, "Ana", "ana@example.com", "EMAIL", List.of(), 1));

        verifyNoInteractions(service);
    }

    @Test
    void unLoteRecibidoAvisaAlDonanteYSiFallaNoCorta() {
        CargaRegistradaEvent lote = new CargaRegistradaEvent(9L, 41L, "Ana", "", "EMAIL", List.of("1 unidad de Mesa (nuevo)"), 1);
        doThrow(new BusinessException("Sin contacto")).when(service).procesarLoteRecibido(lote);

        assertDoesNotThrow(() -> listener.onCargaRegistrada(lote));

        verify(service).procesarLoteRecibido(lote);
    }

    @Test
    void unErrorDeNegocioNoTiraAbajoElListener() {
        EntregaFallidaEvent fallida = new EntregaFallidaEvent("entrega-1", 2L, List.of(10L), "Cerrado", null);
        MisionCompletadaEvent mision = new MisionCompletadaEvent(7L, "EMAIL", "carla@example.com", 1L, "Primera Entrega", null, 3L, "Destino", null, null);
        doThrow(new BusinessException("sin contacto")).when(service).procesarEntregaFallida(fallida);
        doThrow(new BusinessException("sin contacto")).when(service).procesarMisionCompletada(mision);

        assertDoesNotThrow(() -> listener.onEntregaFallida(fallida));
        assertDoesNotThrow(() -> listener.onMisionCompletada(mision));
    }
}
