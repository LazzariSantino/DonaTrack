package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CargaRegistradaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores.ClienteBrevo;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa.SpringDataNotificacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class AvisoDelLoteRecibidoTest {

    private static final CargaRegistradaEvent LOTE_DE_ANA = new CargaRegistradaEvent(
            9L, 41L, "Ana Pérez", "ana@example.com", "EMAIL",
            List.of("6 unidades de Silla de madera (usado)", "1 unidad de Mesa (nuevo)",
                    "100 unidades de Fideos secos", "50 unidades de Latas de tomate"),
            4);

    @Autowired
    private NotificacionService service;

    @Autowired
    private SpringDataNotificacionRepository repositorio;

    @MockitoBean
    private ClienteBrevo correo;

    @BeforeEach
    void limpiar() {
        repositorio.deleteAll();
    }

    @Test
    void elDonanteRecibeElDetalleDelLoteYEnCuantasDonacionesQuedo() {
        service.procesarLoteRecibido(LOTE_DE_ANA);

        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(any(), eq("ana@example.com"), eq("Donación recibida — DonaTrack"), texto.capture());
        assertTrue(texto.getValue().contains("Ana Pérez"));
        assertTrue(texto.getValue().contains("6 unidades de Silla de madera (usado)"));
        assertTrue(texto.getValue().contains("50 unidades de Latas de tomate"));
        assertTrue(texto.getValue().contains("4 donaciones"));
        assertTrue(texto.getValue().contains("/mis-donaciones"));

        Notificacion guardada = repositorio.findAll().getFirst();
        assertEquals(MotivoNotificacion.LOTE_RECIBIDO, guardada.getMotivo());
        assertEquals(41L, guardada.getPersonaId());
        assertEquals("DONANTE", guardada.getTipoPersona());
    }

    @Test
    void unLoteQueQuedaEnUnaSolaDonacionLoDiceEnSingular() {
        service.procesarLoteRecibido(new CargaRegistradaEvent(
                10L, 41L, "Ana Pérez", "ana@example.com", "EMAIL", List.of("1 unidad de Mesa (nuevo)"), 1));

        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(any(), any(), any(), texto.capture());
        assertTrue(texto.getValue().contains("1 donación"));
    }

    @Test
    void unEventoSinElDetalleIgualAvisaQueRecibimosLaDonacion() {
        service.procesarLoteRecibido(new CargaRegistradaEvent(12L, 41L, "Ana Pérez", "ana@example.com", "EMAIL", null, null));

        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(any(), any(), any(), texto.capture());
        assertTrue(texto.getValue().contains("Recibimos tu donación en el depósito"));
        assertTrue(texto.getValue().contains("/mis-donaciones"));
    }

    @Test
    void sinContactoNoSeMandaNada() {
        CargaRegistradaEvent sinContacto = new CargaRegistradaEvent(
                11L, 41L, "Ana Pérez", " ", "EMAIL", List.of("1 unidad de Mesa (nuevo)"), 1);

        assertThrows(RuntimeException.class, () -> service.procesarLoteRecibido(sinContacto));
        verify(correo, never()).enviar(any(), any(), any(), any());
    }
}
