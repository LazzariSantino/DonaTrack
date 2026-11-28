package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.DonacionConContactoResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.EntidadConContactoResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonacionAsignadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoPersona;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa.SpringDataNotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.canales.CanalesDeEnvio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;

@SpringBootTest
@ActiveProfiles("test")
class AvisosDeLasEntregasTest {

    private static final Pageable PRIMERA_PAGINA = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));
    private static final Long DONANTE = 7L;
    private static final Long ENTIDAD = 2L;
    private static final List<String> REPRESENTANTES = List.of("ana@example.com", "PEQUES@example.com");

    @Autowired
    private NotificacionService service;

    @Autowired
    private SpringDataNotificacionRepository repositorio;

    @MockitoBean(name = "restTemplateDeServicios")
    private RestTemplate restTemplate;

    @Autowired
    private CanalesDeEnvio canales;

    @BeforeEach
    void preparar() {
        repositorio.deleteAll();
        canales.reiniciar();
        doReturn(ResponseEntity.ok(List.of(new DonacionConContactoResponse(
                DONANTE, "EMAIL", "carla@example.com", LocalDate.of(2026, 11, 2), List.of()))))
                .when(restTemplate).exchange(contains("/donaciones/contactos-batch"), eq(HttpMethod.POST),
                        any(HttpEntity.class), any(ParameterizedTypeReference.class));
        doReturn(ResponseEntity.ok(List.of(new EntidadConContactoResponse(
                ENTIDAD, "EMAIL", "peques@example.com", "Merendero Los Peques", REPRESENTANTES))))
                .when(restTemplate).exchange(contains("/entidades/contactos-batch"), eq(HttpMethod.POST),
                        any(HttpEntity.class), any(ParameterizedTypeReference.class));
    }

    @Test
    void alAsignarSeLeAvisaAlDonanteYALaEntidad() {
        DonacionAsignadaEvent asignada = new DonacionAsignadaEvent(10L, ENTIDAD, DONANTE, "Merendero Los Peques",
                "Sillas para el comedor", "EMAIL", "carla@example.com", "EMAIL", "peques@example.com", LocalDateTime.now(),
                REPRESENTANTES);

        service.procesarDonacionAsignada(asignada, false);
        service.procesarDonacionAsignada(asignada, true);

        assertEquals("¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: Merendero Los Peques",
                this.ultimoDe(TipoPersona.DONANTE, DONANTE).mensaje());
        assertTrue(this.ultimoDe(TipoPersona.ENTIDAD, ENTIDAD).mensaje().endsWith("Sillas para el comedor"));
    }

    @Test
    void alIniciarLaRutaAmbosRecibenElLinkDeSeguimiento() {
        service.procesarRutaIniciada(new RutaIniciadaEvent("ruta-1", "camion-1", List.of(ENTIDAD), List.of(10L),
                List.of(new RutaIniciadaEvent.EntregaEnCamino(ENTIDAD, List.of(10L), "tok-123"))));

        NotificacionResponse alDonante = this.ultimoDe(TipoPersona.DONANTE, DONANTE);
        NotificacionResponse aLaEntidad = this.ultimoDe(TipoPersona.ENTIDAD, ENTIDAD);
        assertEquals("RUTA_INICIADA", alDonante.motivo());
        assertTrue(alDonante.mensaje().contains("http://localhost:8085/seguir/tok-123"), alDonante.mensaje());
        assertTrue(aLaEntidad.mensaje().contains("http://localhost:8085/seguir/tok-123"), aLaEntidad.mensaje());
    }

    @Test
    void laEntregaExitosaLeDejaElComprobanteYElAgradecimientoAlDonante() {
        service.procesarEntregaExitosa(new EntregaExitosaEvent("entrega-1", ENTIDAD, List.of(10L), "camion-1",
                "AB123CD", LocalDateTime.of(2026, 11, 24, 15, 30)));

        NotificacionResponse alDonante = this.ultimoDe(TipoPersona.DONANTE, DONANTE);
        assertEquals("ENTREGA_EXITOSA", alDonante.motivo());
        assertTrue(alDonante.mensaje().contains("COMPROBANTE DE ENTREGA"), alDonante.mensaje());
        assertTrue(alDonante.mensaje().contains("Fecha: 2026-11-24"), alDonante.mensaje());
        assertTrue(alDonante.mensaje().contains("Hora: 15:30"), alDonante.mensaje());
        assertTrue(alDonante.mensaje().contains("Transporte: AB123CD"), alDonante.mensaje());
        assertTrue(alDonante.mensaje().endsWith("¡Gracias por tu compromiso!"), alDonante.mensaje());

        NotificacionResponse aLaEntidad = this.ultimoDe(TipoPersona.ENTIDAD, ENTIDAD);
        assertTrue(aLaEntidad.mensaje().startsWith("Estimados miembros de Merendero Los Peques"), aLaEntidad.mensaje());
        assertTrue(aLaEntidad.mensaje().contains("COMPROBANTE DE RECEPCIÓN"), aLaEntidad.mensaje());
    }

    @Test
    void laEntregaFallidaLesLlegaConElMotivoALaEntidadYAlDonante() {
        service.procesarEntregaFallida(new EntregaFallidaEvent("entrega-1", ENTIDAD, List.of(10L), "Sede cerrada",
                LocalDateTime.now()));

        NotificacionResponse alDonante = this.ultimoDe(TipoPersona.DONANTE, DONANTE);
        NotificacionResponse aLaEntidad = this.ultimoDe(TipoPersona.ENTIDAD, ENTIDAD);
        assertEquals("ENTREGA_FALLIDA", alDonante.motivo());
        assertTrue(alDonante.mensaje().contains("Motivo reportado: Sede cerrada"), alDonante.mensaje());
        assertEquals("ENTREGA_FALLIDA", aLaEntidad.motivo());
        assertTrue(aLaEntidad.mensaje().contains("Motivo registrado: Sede cerrada"), aLaEntidad.mensaje());
        assertEquals(1, service.buscar(TipoPersona.ADMIN, TipoPersona.ADMINISTRACION, null, PRIMERA_PAGINA).contenido().size());
    }

    @Test
    void losRepresentantesRecibenPorCorreoUnaCopiaDeCadaAvisoALaEntidad() {
        service.procesarDonacionAsignada(new DonacionAsignadaEvent(10L, ENTIDAD, DONANTE, "Merendero Los Peques",
                "Sillas", "EMAIL", "carla@example.com", "EMAIL", "peques@example.com", LocalDateTime.now(),
                REPRESENTANTES), true);
        service.procesarRutaIniciada(new RutaIniciadaEvent("ruta-1", "camion-1", List.of(ENTIDAD), List.of(10L),
                List.of(new RutaIniciadaEvent.EntregaEnCamino(ENTIDAD, List.of(10L), "tok-123"))));
        service.procesarEntregaExitosa(new EntregaExitosaEvent("entrega-1", ENTIDAD, List.of(10L), "camion-1",
                "AB123CD", LocalDateTime.now()));
        service.procesarEntregaFallida(new EntregaFallidaEvent("entrega-2", ENTIDAD, List.of(10L), "Sede cerrada",
                LocalDateTime.now()));

        List<Notificacion> aAna = repositorio.findAll().stream()
                .filter(n -> "ana@example.com".equals(n.getDestinatario())).toList();
        assertEquals(List.of("DONACION_ASIGNADA", "RUTA_INICIADA", "ENTREGA_EXITOSA", "ENTREGA_FALLIDA"),
                aAna.stream().map(n -> n.getMotivo().name()).toList());
        assertTrue(aAna.stream().allMatch(n -> "EMAIL".equals(n.getMedio()) && n.getPersonaId() == null));
        assertEquals(4, repositorio.findAll().stream()
                .filter(n -> "peques@example.com".equalsIgnoreCase(n.getDestinatario())).count());
        assertEquals(4, service.buscar(TipoPersona.ENTIDAD, ENTIDAD, null, PRIMERA_PAGINA).contenido().size());
    }

    private NotificacionResponse ultimoDe(String tipoPersona, Long id) {
        List<NotificacionResponse> bandeja = service.buscar(tipoPersona, id, null, PRIMERA_PAGINA).contenido();
        assertEquals(1, bandeja.size(), "bandeja de " + tipoPersona + " " + id);
        return bandeja.getFirst();
    }
}
