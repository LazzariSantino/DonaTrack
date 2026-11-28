package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.DonacionConContactoResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.EntidadConContactoResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.IntegracionException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoPersona;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa.SpringDataNotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.canales.CanalesDeEnvio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

// Una entrega fallida es, antes que nada, un problema del depósito: tiene que reprogramarla.
// El aviso a administración vive en su propia bandeja y no depende de los demás.
@SpringBootTest
@ActiveProfiles("test")
class NotificacionAdministracionTest {

    private static final Pageable PRIMERA_PAGINA = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));

    private static final EntregaFallidaEvent ENTREGA_FALLIDA = new EntregaFallidaEvent(
            "entrega-1", 2L, List.of(3L, 4L), "Sede cerrada", LocalDateTime.now());

    @Autowired
    private NotificacionService service;

    @Autowired
    private SpringDataNotificacionRepository repositorio;

    // Los datos de contacto los da donaciones-service, que en el test no existe.
    @MockitoBean(name = "restTemplateDeServicios")
    private RestTemplate restTemplate;

    @Autowired
    private CanalesDeEnvio canales;

    @BeforeEach
    void limpiar() {
        repositorio.deleteAll();
        canales.reiniciar();
    }

    @Test
    void laEntregaFallidaLeLlegaAAdministracion() {
        this.conContactos();

        service.procesarEntregaFallida(ENTREGA_FALLIDA);

        List<NotificacionResponse> bandeja = service.buscar(TipoPersona.ADMIN, TipoPersona.ADMINISTRACION, null, PRIMERA_PAGINA).contenido();
        assertEquals(1, bandeja.size());
        NotificacionResponse aviso = bandeja.getFirst();
        assertEquals("ENTREGA_FALLIDA", aviso.motivo());
        assertEquals("PLATAFORMA", aviso.medio());
        assertEquals("La entrega de DON-3 y DON-4 a Merendero Los Peques no se pudo hacer: Sede cerrada. "
                + "Hay que reprogramarla.", aviso.mensaje());
        // No sale por ningún canal externo: guardarlo ya es entregarlo.
        assertEquals("COMPLETADA", aviso.estadoActual().tipo());
    }

    @Test
    void elAvisoSaleAunqueNoSePuedaAvisarAlResto() {
        doThrow(new ResourceAccessException("donaciones-service no contesta")).when(restTemplate)
                .exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), any(ParameterizedTypeReference.class));

        // A las personas no se les pudo avisar (el listener lo registra y sigue)...
        assertThrows(IntegracionException.class, () -> service.procesarEntregaFallida(ENTREGA_FALLIDA));

        // ...pero el depósito ya se enteró.
        List<NotificacionResponse> bandeja = service.buscar(TipoPersona.ADMIN, TipoPersona.ADMINISTRACION, null, PRIMERA_PAGINA).contenido();
        assertEquals(1, bandeja.size());
        assertTrue(bandeja.getFirst().mensaje().contains("a la entidad 2 no se pudo hacer"), bandeja.getFirst().mensaje());
    }

    @Test
    void administracionPuedeMarcarSusAvisosComoLeidos() {
        this.conContactos();
        service.procesarEntregaFallida(ENTREGA_FALLIDA);
        assertEquals(1, service.resumenDe(TipoPersona.ADMIN, TipoPersona.ADMINISTRACION, 3).noLeidas());

        service.marcarTodasComoLeidas(TipoPersona.ADMIN, TipoPersona.ADMINISTRACION);

        assertEquals(0, service.resumenDe(TipoPersona.ADMIN, TipoPersona.ADMINISTRACION, 3).noLeidas());
    }

    // Sin credenciales de correo el aviso a la persona queda en su bandeja, marcado como
    // fallido y con el motivo.
    @Test
    void sinCorreoConfiguradoElAvisoQuedaEnLaBandejaConElMotivo() {
        this.conContactos();

        service.procesarEntregaFallida(ENTREGA_FALLIDA);

        NotificacionResponse alDonante = service.buscar(TipoPersona.DONANTE, 7L, null, PRIMERA_PAGINA).contenido().getFirst();
        assertEquals("FALLIDA", alDonante.estadoActual().tipo());
        assertTrue(alDonante.estadoActual().detalle().contains("BREVO_API_KEY"), alDonante.estadoActual().detalle());
    }

    private void conContactos() {
        doReturn(ResponseEntity.ok(List.of(new DonacionConContactoResponse(
                7L, "EMAIL", "carla@example.com", LocalDate.now(), List.of()))))
                .when(restTemplate).exchange(contains("/donaciones/contactos-batch"), eq(HttpMethod.POST),
                        any(HttpEntity.class), any(ParameterizedTypeReference.class));
        doReturn(ResponseEntity.ok(List.of(new EntidadConContactoResponse(
                2L, "EMAIL", "peques@example.com", "Merendero Los Peques", List.of()))))
                .when(restTemplate).exchange(contains("/entidades/contactos-batch"), eq(HttpMethod.POST),
                        any(HttpEntity.class), any(ParameterizedTypeReference.class));
    }
}
