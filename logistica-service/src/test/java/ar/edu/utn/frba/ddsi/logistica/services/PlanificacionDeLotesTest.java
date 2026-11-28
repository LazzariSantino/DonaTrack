package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.adapters.PlanificadorRutasExternoAdapter;
import ar.edu.utn.frba.ddsi.logistica.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.DonacionParaPlanificarDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.PlanificacionExternaRequest;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.DetalleEntregaPlanificada;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Direccion;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.impl.PlanificacionRutasServiceImpl;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// El proveedor acepta 100 entregas y 10 camiones por solicitud, y la consigna cuenta 100
// donaciones: ninguna solicitud puede pasarse de ahí, y los lotes que no entran en la flota
// de una jornada tienen que ir a las jornadas siguientes en vez de quedar esperando.
class PlanificacionDeLotesTest {

    private final DonacionesClient donaciones = mock(DonacionesClient.class);
    private final CamionRepository camiones = mock(CamionRepository.class);
    private final PlanificadorRutasExternoAdapter planificador = mock(PlanificadorRutasExternoAdapter.class);
    private final SolicitudesEnMemoria solicitudes = new SolicitudesEnMemoria();
    private final RutaService rutaService = mock(RutaService.class);

    private PlanificacionRutasServiceImpl servicioCon(int jornadas, int reintentos) {
        return new PlanificacionRutasServiceImpl(donaciones, camiones, planificador, solicitudes, rutaService,
                jornadas, reintentos, "");
    }

    @Test
    void ningunLotePasaDeCienDonacionesNiDeCienEntregas() {
        this.hayDonaciones(250, 1);
        this.hayCamiones(10);

        servicioCon(5, 1).planificarRutasDelDia();

        List<List<PlanificacionExternaRequest.DeliveryRequest>> lotes = this.lotesEnviados();
        assertEquals(3, lotes.size());
        assertEquals(250, lotes.stream().mapToInt(List::size).sum());
        lotes.forEach(lote -> assertTrue(lote.size() <= 100, "un lote se fue a " + lote.size() + " entregas"));
    }

    // Una entidad es una sola dirección: sus donaciones son una entrega con el peso sumado.
    @Test
    void lasDonacionesDeUnaEntidadViajanComoUnaSolaEntrega() {
        this.hayDonaciones(8, 4);
        this.hayCamiones(2);

        servicioCon(1, 1).planificarRutasDelDia();

        // 8 donaciones de a 4 por entidad son 2 entregas, y cada una lleva el peso de las suyas.
        List<PlanificacionExternaRequest.DeliveryRequest> lote = this.lotesEnviados().getFirst();
        assertEquals(2, lote.size());
        assertEquals(2.0, lote.getFirst().getWeightKg(), 0.0001);
    }

    // Con 5 camiones entra un lote por jornada: los otros dos van a las jornadas siguientes.
    @Test
    void losLotesQueNoEntranEnLaFlotaDelDiaVanALasJornadasSiguientes() {
        this.hayDonaciones(250, 1);
        this.hayCamiones(5);

        servicioCon(3, 1).planificarRutasDelDia();

        List<LocalDate> jornadas = this.jornadasEnviadas();
        LocalDate manana = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(1);
        assertEquals(List.of(manana, manana.plusDays(1), manana.plusDays(2)), jornadas);
    }

    private PlanificacionRutasServiceImpl aLas(int hora, PlanificacionRutasServiceImpl servicio) {
        java.time.ZoneId zona = ZoneId.of("America/Argentina/Buenos_Aires");
        java.time.Instant instante = LocalDate.now(zona).atTime(hora, 7).atZone(zona).toInstant();
        org.springframework.test.util.ReflectionTestUtils.setField(servicio, "reloj", java.time.Clock.fixed(instante, zona));
        return servicio;
    }

    @Test
    void aDemandaAntesDeLasSeisLaRutaEsParaHoyYLaVentanaArrancaAhora() {
        this.hayDonaciones(4, 1);
        this.hayCamiones(2);

        aLas(10, servicioCon(3, 1)).planificarAhora();

        LocalDate hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        assertEquals(List.of(hoy), this.jornadasEnviadas());
        ArgumentCaptor<PlanificacionExternaRequest.TimeWindowRequest> ventana =
                ArgumentCaptor.forClass(PlanificacionExternaRequest.TimeWindowRequest.class);
        verify(planificador).solicitarPlanificacion(any(), ventana.capture(), any(), anyList(), anyList(), anyMap(), anyInt());
        assertEquals(hoy.atTime(10, 10).atZone(ZoneId.of("America/Argentina/Buenos_Aires")).toInstant().toString(),
                ventana.getValue().getStart());
    }

    @Test
    void aDemandaEsHoyAunqueHayaSolicitudesParaDiasSiguientes() {
        this.hayDonaciones(4, 1);
        this.hayCamiones(2);
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        solicitudes.save(new ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.SolicitudPlanificacion(
                "vieja", java.util.Map.of(), hoy.plusDays(2), 0));

        aLas(10, servicioCon(3, 1)).planificarAhora();

        assertEquals(List.of(hoy), this.jornadasEnviadas());
    }

    @Test
    void aDemandaDespuesDeLasSeisLaRutaEsParaManiana() {
        this.hayDonaciones(4, 1);
        this.hayCamiones(2);

        aLas(19, servicioCon(3, 1)).planificarAhora();

        assertEquals(List.of(LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(1)), this.jornadasEnviadas());
    }

    @Test
    void elCronSiguePlanificandoLaProximaJornada() {
        this.hayDonaciones(4, 1);
        this.hayCamiones(2);

        aLas(4, servicioCon(3, 1)).planificarRutasDelDia();

        assertEquals(List.of(LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(1)), this.jornadasEnviadas());
    }

    @Test
    void noSePlanificaConCamionesQueYaTienenUnaRutaActiva() {
        this.hayDonaciones(4, 1);
        this.hayCamiones(3);
        Camion ocupado = camiones.findAll().getFirst();
        when(rutaService.activaDeCamion(ocupado.getIdCamion().toHexString()))
                .thenReturn(java.util.Optional.of(org.mockito.Mockito.mock(
                        ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse.class)));

        aLas(10, servicioCon(3, 1)).planificarAhora();

        ArgumentCaptor<List<PlanificacionExternaRequest.TruckRequest>> flota = ArgumentCaptor.forClass(List.class);
        verify(planificador).solicitarPlanificacion(any(), any(), any(), flota.capture(), anyList(), anyMap(), anyInt());
        assertEquals(2, flota.getValue().size());
        org.junit.jupiter.api.Assertions.assertTrue(flota.getValue().stream()
                .noneMatch(t -> t.getTruckId().equals(ocupado.getIdCamion().toHexString())));
    }

    @Test
    void sinJornadasSuficientesElRestoEsperaLaProximaCorrida() {
        this.hayDonaciones(250, 1);
        this.hayCamiones(5);

        servicioCon(1, 1).planificarRutasDelDia();

        assertEquals(1, this.lotesEnviados().size());
    }

    // Un camión en dos solicitudes de la misma jornada volvería con dos rutas que se pisan.
    @Test
    void ningunCamionSeRepiteEnLaMismaJornada() {
        this.hayDonaciones(250, 1);
        this.hayCamiones(25);

        servicioCon(3, 1).planificarRutasDelDia();

        ArgumentCaptor<List<PlanificacionExternaRequest.TruckRequest>> flotas = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<LocalDate> dias = ArgumentCaptor.forClass(LocalDate.class);
        verify(planificador, org.mockito.Mockito.atLeastOnce()).solicitarPlanificacion(any(), any(),
                dias.capture(), flotas.capture(), anyList(), anyMap(), anyInt());

        Map<LocalDate, Set<String>> camionesPorJornada = new HashMap<>();
        for (int i = 0; i < dias.getAllValues().size(); i++) {
            Set<String> yaUsados = camionesPorJornada.computeIfAbsent(dias.getAllValues().get(i), d -> new HashSet<>());
            for (PlanificacionExternaRequest.TruckRequest camion : flotas.getAllValues().get(i)) {
                assertTrue(yaUsados.add(camion.getTruckId()),
                        "el camión " + camion.getTruckId() + " quedó en dos solicitudes del " + dias.getAllValues().get(i));
            }
        }
    }

    // Lo que el planificador devuelve sin asignar es responsabilidad nuestra: se vuelve a pedir.
    @Test
    void lasEntregasSinAsignarSeVuelvenAPedir() {
        this.hayCamiones(3);
        solicitudes.save(this.solicitudConSinAsignar("primera", 0));

        servicioCon(3, 1).replanificarNoAsignadas();

        List<PlanificacionExternaRequest.DeliveryRequest> lote = this.lotesEnviados().getFirst();
        assertEquals(1, lote.size());
        assertEquals("ENT-7", lote.getFirst().getDeliveryCode());
        assertEquals(12.5, lote.getFirst().getWeightKg(), 0.0001);
    }

    @Test
    void lasEntregasSinAsignarNoSeVuelvenAPedirParaSiempre() {
        this.hayCamiones(3);
        solicitudes.save(this.solicitudConSinAsignar("ya-reintentada", 1));

        servicioCon(3, 1).replanificarNoAsignadas();

        verify(planificador, never()).solicitarPlanificacion(any(), any(), any(), anyList(), anyList(), anyMap(), anyInt());
    }

    // Mientras esperan la replanificación no se las vuelve a pedir desde la corrida diaria.
    @Test
    void laCorridaDiariaNoPisaLasQueEsperanReplanificacion() {
        this.hayCamiones(3);
        solicitudes.save(this.solicitudConSinAsignar("primera", 0));
        when(donaciones.obtenerDonacionesParaPlanificacion(any(Pageable.class)))
                .thenReturn(List.of(this.donacion(77L, 7L)));

        servicioCon(3, 1).planificarRutasDelDia();

        verify(planificador, never()).solicitarPlanificacion(any(), any(), any(), anyList(), anyList(), anyMap(), anyInt());
    }

    private SolicitudPlanificacion solicitudConSinAsignar(String requestId, int intento) {
        SolicitudPlanificacion solicitud = new SolicitudPlanificacion(requestId,
                Map.of("ENT-7", new DetalleEntregaPlanificada(7L, List.of(77L), this.direccion(), 12.5, 0.8)),
                LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(1), intento);
        solicitud.marcarCompletada(List.of("ENT-7"));
        return solicitud;
    }

    @SuppressWarnings("unchecked")
    private List<List<PlanificacionExternaRequest.DeliveryRequest>> lotesEnviados() {
        ArgumentCaptor<List<PlanificacionExternaRequest.DeliveryRequest>> lotes = ArgumentCaptor.forClass(List.class);
        verify(planificador, org.mockito.Mockito.atLeastOnce()).solicitarPlanificacion(any(), any(), any(),
                anyList(), lotes.capture(), anyMap(), anyInt());
        return lotes.getAllValues();
    }

    private List<LocalDate> jornadasEnviadas() {
        ArgumentCaptor<LocalDate> dias = ArgumentCaptor.forClass(LocalDate.class);
        verify(planificador, org.mockito.Mockito.atLeastOnce()).solicitarPlanificacion(any(), any(),
                dias.capture(), anyList(), anyList(), anyMap(), anyInt());
        return dias.getAllValues();
    }

    // Reparte las donaciones entre entidades, de a porDonacionesPorEntidad por cada una.
    private void hayDonaciones(int cuantas, int porEntidad) {
        List<DonacionParaPlanificarDTO> todas = IntStream.range(0, cuantas)
                .mapToObj(i -> this.donacion(i + 1L, (long) (i / porEntidad) + 1))
                .toList();
        when(donaciones.obtenerDonacionesParaPlanificacion(any(Pageable.class))).thenAnswer(invocacion -> {
            Pageable pageable = invocacion.getArgument(0);
            int desde = (int) pageable.getOffset();
            if (desde >= todas.size()) {
                return List.of();
            }
            return todas.subList(desde, Math.min(todas.size(), desde + pageable.getPageSize()));
        });
    }

    private DonacionParaPlanificarDTO donacion(Long id, Long entidadId) {
        return new DonacionParaPlanificarDTO(id, entidadId, "Av. Amancio Alcorta", 2340, null, null,
                "Barracas", "CABA", "C1283", -34.64, -58.38, 0.5, 0.1);
    }

    private void hayCamiones(int cuantos) {
        List<Camion> flota = new ArrayList<>();
        for (int i = 0; i < cuantos; i++) {
            Camion camion = new Camion("AE 12" + i + " CD", "Iveco", "Daily", 12.0, 2.6, 1500.0);
            camion.setIdCamion(new ObjectId());
            flota.add(camion);
        }
        when(camiones.findAll()).thenReturn(flota);
    }

    private Direccion direccion() {
        return new Direccion("Av. Amancio Alcorta", 2340, null, null, "Barracas", "CABA", "C1283", -34.64, -58.38);
    }
}
