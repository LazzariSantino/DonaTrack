package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ConteoNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoPersona;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa.SpringDataNotificacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Lo que consume la campana y la bandeja del front: las notificaciones de una persona,
// cuántas tiene sin leer y el marcado como leídas.
@SpringBootTest
@ActiveProfiles("test")
class BandejaDeNotificacionesTest {

    private static final Long DONANTE_ID = 7L;
    private static final Pageable PRIMERA_PAGINA = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));

    @Autowired
    private NotificacionService service;

    @Autowired
    private SpringDataNotificacionRepository repositorio;

    @BeforeEach
    void limpiar() {
        repositorio.deleteAll();
    }

    @Test
    void laBandejaTraeSoloLasDeLaPersonaDeLaMasNuevaALaMasVieja() {
        Notificacion vieja = guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.DONACION_ASIGNADA);
        guardar(DONANTE_ID, TipoPersona.ENTIDAD, MotivoNotificacion.DONACION_ASIGNADA);
        guardar(99L, TipoPersona.DONANTE, MotivoNotificacion.DONACION_ASIGNADA);
        Notificacion nueva = guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.MISION_COMPLETADA);

        List<NotificacionResponse> bandeja = service.buscar("donante", DONANTE_ID, null, PRIMERA_PAGINA).contenido();

        assertEquals(List.of(nueva.getId(), vieja.getId()), bandeja.stream().map(NotificacionResponse::id).toList());
        assertEquals("MISION_COMPLETADA", bandeja.getFirst().motivo());
        assertFalse(bandeja.getFirst().leida());
    }

    @Test
    void elResumenCuentaLasNoLeidasYRecortaLasUltimas() {
        guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.DONACION_ASIGNADA);
        Notificacion leida = guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.RUTA_INICIADA);
        guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.ENTREGA_EXITOSA);
        Notificacion ultima = guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.CAMBIO_CATEGORIA);
        service.marcarComoLeida(leida.getId());

        ResumenNotificacionesResponse resumen = service.resumenDe(TipoPersona.DONANTE, DONANTE_ID, 2);

        assertEquals(3, resumen.noLeidas());
        assertEquals(2, resumen.ultimas().size());
        assertEquals(ultima.getId(), resumen.ultimas().getFirst().id());
    }

    @Test
    void marcarComoLeidaDosVecesNoDuplicaElEstado() {
        Notificacion notificacion = guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.DONANTE_INACTIVO);

        service.marcarComoLeida(notificacion.getId());
        NotificacionResponse respuesta = service.marcarComoLeida(notificacion.getId());

        assertTrue(respuesta.leida());
        assertEquals("LEIDA", respuesta.estadoActual().tipo());
        assertEquals(List.of("PENDIENTE", "COMPLETADA", "LEIDA"),
                respuesta.historialNotificaciones().stream().map(e -> e.tipo()).toList());
    }

    @Test
    void marcarTodasSoloTocaLasDeEsaPersona() {
        guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.DONACION_ASIGNADA);
        guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.ENTREGA_FALLIDA);
        guardar(DONANTE_ID, TipoPersona.ENTIDAD, MotivoNotificacion.DONACION_ASIGNADA);

        service.marcarTodasComoLeidas(TipoPersona.DONANTE, DONANTE_ID);

        assertEquals(0, service.resumenDe(TipoPersona.DONANTE, DONANTE_ID, 5).noLeidas());
        assertEquals(1, service.resumenDe(TipoPersona.ENTIDAD, DONANTE_ID, 5).noLeidas());
    }

    @Test
    void laBandejaExigeUnaPersonaValida() {
        assertThrows(BusinessException.class, () -> service.buscar("CHOFER", DONANTE_ID, null, PRIMERA_PAGINA).contenido());
        assertThrows(BusinessException.class, () -> service.buscar(TipoPersona.DONANTE, null, null, PRIMERA_PAGINA).contenido());
        assertThrows(BusinessException.class, () -> service.resumenDe(TipoPersona.DONANTE, DONANTE_ID, 0));
        assertThrows(BusinessException.class,
                () -> service.buscar(TipoPersona.DONANTE, DONANTE_ID, List.of("INVENTADO"), PRIMERA_PAGINA));
    }

    @Test
    void laBandejaSePaginaYSeFiltraPorMotivo() {
        for (int i = 0; i < 3; i++) {
            guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.DONACION_ASIGNADA);
        }
        Notificacion mision = guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.MISION_COMPLETADA);
        guardar(99L, TipoPersona.DONANTE, MotivoNotificacion.MISION_COMPLETADA);

        Pagina<NotificacionResponse> primera = service.buscar(TipoPersona.DONANTE, DONANTE_ID, null,
                PageRequest.of(0, 3, Sort.by(Sort.Direction.DESC, "id")));
        assertEquals(3, primera.contenido().size());
        assertEquals(4, primera.totalElementos());
        assertEquals(2, primera.totalPaginas());
        assertTrue(primera.primera());
        assertFalse(primera.ultima());
        assertEquals(mision.getId(), primera.contenido().getFirst().id());

        Pagina<NotificacionResponse> misiones = service.buscar(TipoPersona.DONANTE, DONANTE_ID,
                List.of("MISION_COMPLETADA"), PRIMERA_PAGINA);
        assertEquals(List.of(mision.getId()), misiones.contenido().stream().map(NotificacionResponse::id).toList());

        assertEquals(5, service.buscar(null, null, null, PRIMERA_PAGINA).totalElementos());
    }

    @Test
    void losConteosSalenDeLaBaseSinTraerLasNotificaciones() {
        guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.DONACION_ASIGNADA);
        guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.DONACION_ASIGNADA);
        Notificacion leida = guardar(DONANTE_ID, TipoPersona.DONANTE, MotivoNotificacion.MISION_COMPLETADA);
        guardar(99L, TipoPersona.DONANTE, MotivoNotificacion.MISION_COMPLETADA);
        service.marcarComoLeida(leida.getId());

        ConteoNotificacionesResponse delDonante = service.contar(TipoPersona.DONANTE, DONANTE_ID);
        assertEquals(3, delDonante.total());
        assertEquals(2, delDonante.sinLeer());
        assertEquals(Map.of("DONACION_ASIGNADA", 2L, "MISION_COMPLETADA", 1L), delDonante.porMotivo());

        ConteoNotificacionesResponse deTodos = service.contar(null, null);
        assertEquals(4, deTodos.total());
        assertEquals(3, deTodos.sinLeer());
    }

    private Notificacion guardar(Long personaId, String tipoPersona, MotivoNotificacion motivo) {
        Notificacion notificacion = new Notificacion("Mensaje de prueba.", "persona@donatrack.org", "EMAIL",
                personaId, tipoPersona, motivo);
        notificacion.marcarComoCompletada();
        return repositorio.save(notificacion);
    }
}
