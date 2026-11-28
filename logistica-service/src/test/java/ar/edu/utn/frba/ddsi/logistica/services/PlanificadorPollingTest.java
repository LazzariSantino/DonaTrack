package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.adapters.PlanificadorRutasExternoAdapter;
import ar.edu.utn.frba.ddsi.logistica.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.EstadoPlanificacionExternaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificadaDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.StopPlanificadoDTO;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.DetalleEntregaPlanificada;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.EstadoSolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Direccion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.SolicitudPlanificacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.impl.PlanificacionRutasServiceImpl;
import ar.edu.utn.frba.ddsi.logistica.services.impl.RutaServiceImpl;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Del resultado de una planificación uno se entera por el webhook o consultando el estado.
// Los dos caminos terminan en recibirPlanificacion y no pueden pisarse.
class PlanificadorPollingTest {

    private final SolicitudesEnMemoria solicitudes = new SolicitudesEnMemoria();
    private final PlanificadorRutasExternoAdapter planificador = mock(PlanificadorRutasExternoAdapter.class);
    private final RutaService rutaService = mock(RutaService.class);
    private final PlanificacionRutasServiceImpl planificacion = new PlanificacionRutasServiceImpl(
            mock(DonacionesClient.class), mock(CamionRepository.class), planificador, solicitudes, rutaService,
            3, 1, "");

    @Test
    void soloSeConsultanLasSolicitudesAbiertas() {
        solicitudes.save(solicitud("abierta"));
        SolicitudPlanificacion cerrada = solicitud("cerrada");
        cerrada.marcarCompletada(List.of());
        solicitudes.save(cerrada);
        when(planificador.consultarEstado("abierta")).thenReturn(estado("abierta", "PROCESSING"));

        planificacion.consultarSolicitudesAbiertas();

        verify(planificador).consultarEstado("abierta");
        verify(planificador, never()).consultarEstado("cerrada");
        verify(rutaService, never()).recibirPlanificacion(any());
    }

    @Test
    void elResultadoConsultadoEntraPorElMismoCaminoQueElWebhook() {
        solicitudes.save(solicitud("lista"));
        when(planificador.consultarEstado("lista")).thenReturn(estado("lista", "COMPLETED"));

        planificacion.consultarSolicitudesAbiertas();

        ArgumentCaptor<RutaPlanificacionCallbackRequest> recibido = ArgumentCaptor.forClass(RutaPlanificacionCallbackRequest.class);
        verify(rutaService).recibirPlanificacion(recibido.capture());
        assertEquals("lista", recibido.getValue().requestId());
        assertTrue(recibido.getValue().fueExitoso());
    }

    @Test
    void unaSolicitudSinRespuestaPorMediaHoraSeDaPorFallida() {
        SolicitudPlanificacion vieja = solicitud("vieja");
        ReflectionTestUtils.setField(vieja, "fechaCreacion", LocalDateTime.now().minusMinutes(31));
        solicitudes.save(vieja);
        when(planificador.consultarEstado("vieja")).thenThrow(new ResourceAccessException("sin red"));

        planificacion.consultarSolicitudesAbiertas();

        ArgumentCaptor<RutaPlanificacionCallbackRequest> recibido = ArgumentCaptor.forClass(RutaPlanificacionCallbackRequest.class);
        verify(rutaService).recibirPlanificacion(recibido.capture());
        assertFalse(recibido.getValue().fueExitoso());
        assertEquals("SIN_RESPUESTA", recibido.getValue().error().code());
    }

    // El mock contesta en el momento por el propio callback: al proveedor no se le pregunta.
    @Test
    void enModoMockNoSeConsultaAlProveedor() {
        solicitudes.save(solicitud("mock"));
        when(planificador.esMock()).thenReturn(true);

        planificacion.consultarSolicitudesAbiertas();

        verify(planificador, never()).consultarEstado(anyString());
    }

    @Test
    void siLleganElWebhookYLaConsultaLasRutasSeCreanUnaSolaVez() {
        RutaRepository rutas = mock(RutaRepository.class);
        CamionRepository camiones = mock(CamionRepository.class);
        Camion camion = new Camion("AE 123 CD", "Iveco", "Daily", 12.0, 2.6, 1500.0);
        camion.setIdCamion(new ObjectId());
        when(camiones.findById(camion.getIdCamion())).thenReturn(Optional.of(camion));
        when(rutas.save(any(Ruta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        RutaServiceImpl rutasReales = new RutaServiceImpl(rutas, camiones, mock(EntregaRepository.class), solicitudes,
                mock(LogisticaEventPublisher.class));
        solicitudes.save(new SolicitudPlanificacion("doble",
                Map.of("ENT-2", new DetalleEntregaPlanificada(2L, List.of(5L), direccion())), LocalDate.now()));
        RutaPlanificacionCallbackRequest resultado = RutaPlanificacionCallbackRequest.completado("doble",
                Instant.now().toString(), new RutaPlanificacionCallbackRequest.CallbackData(List.of(new RutaPlanificadaDTO(
                        camion.getIdCamion().toHexString(), "route-1", null, null, 3.5, 20.0,
                        List.of(new StopPlanificadoDTO(1, "ENT-2", null)))), List.of()));

        rutasReales.recibirPlanificacion(resultado);
        rutasReales.recibirPlanificacion(resultado);

        verify(rutas, times(1)).save(any(Ruta.class));
        assertEquals(EstadoSolicitudPlanificacion.COMPLETADA, solicitudes.findByRequestId("doble").orElseThrow().getEstado());
    }

    private static SolicitudPlanificacion solicitud(String requestId) {
        return new SolicitudPlanificacion(requestId, Map.of(), LocalDate.now());
    }

    private static EstadoPlanificacionExternaResponse estado(String requestId, String status) {
        return new EstadoPlanificacionExternaResponse(requestId, status, null, Instant.now().toString(),
                new RutaPlanificacionCallbackRequest.CallbackData(List.of(), List.of()), null);
    }

    private static Direccion direccion() {
        return new Direccion("Av. Amancio Alcorta", 2340, null, null, "Barracas", "CABA", "C1283", -34.64, -58.38);
    }
}
