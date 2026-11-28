package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.adapters.PlanificadorRutasExternoAdapter;
import ar.edu.utn.frba.ddsi.logistica.dto.externo.PlanificacionExternaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.EntregaNoAsignadaDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificadaDTO;
import ar.edu.utn.frba.ddsi.logistica.models.entities.planificacion.DetalleEntregaPlanificada;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Direccion;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// El mock reemplaza al proveedor en la demo: tiene que repartir las entregas entre todos los
// camiones del lote y poder devolver entregas sin asignar, que es el caso que hay que mostrar.
class MockDelPlanificadorTest {

    private final RestTemplate clienteRest = mock(RestTemplate.class);
    private final SolicitudesEnMemoria solicitudes = new SolicitudesEnMemoria();
    private final ObjectMapper mapeador = new ObjectMapper();

    @SuppressWarnings("unchecked")
    private PlanificadorRutasExternoAdapter adapterMock(int noAsignadas) {
        PlanificadorRutasExternoAdapter adapter = new PlanificadorRutasExternoAdapter(clienteRest, solicitudes,
                mapeador, mock(ObjectProvider.class), new SimpleMeterRegistry());
        ReflectionTestUtils.setField(adapter, "mockHabilitado", true);
        ReflectionTestUtils.setField(adapter, "mockNoAsignadas", noAsignadas);
        ReflectionTestUtils.setField(adapter, "clientSecret", "secreto-de-prueba");
        ReflectionTestUtils.setField(adapter, "puertoPropio", "8083");
        return adapter;
    }

    @Test
    void elEstadoDelPlanificadorDistingueMockExternoQueRespondeYExternoCaido() {
        assertEquals("MOCK", this.adapterMock(0).estado().modo());
        assertTrue(this.adapterMock(0).estado().responde());

        PlanificadorRutasExternoAdapter externo = this.adapterMock(0);
        ReflectionTestUtils.setField(externo, "mockHabilitado", false);
        ReflectionTestUtils.setField(externo, "baseUrl", "https://rutas.example.org");
        assertEquals("EXTERNO", externo.estado().modo());
        assertTrue(externo.estado().responde());

        org.mockito.Mockito.when(clienteRest.getForEntity("https://rutas.example.org/health", String.class))
                .thenThrow(new org.springframework.web.client.ResourceAccessException("sin conexión"));
        assertFalse(externo.estado().responde());
    }

    @Test
    void siTodoEntraEnUnCamionUsaUnoSolo() {
        this.pedirPlanificacion(this.adapterMock(0), 9, 3);

        RutaPlanificacionCallbackRequest callback = this.callbackSimulado();
        assertEquals(1, callback.rutas().size());
        assertEquals(9, callback.rutas().getFirst().stops().size());
    }

    @Test
    void llenaCadaCamionHastaSuCapacidadAntesDePasarAlSiguiente() {
        this.pedirPlanificacion(this.adapterMock(0), 25, 3);

        RutaPlanificacionCallbackRequest callback = this.callbackSimulado();
        assertEquals(List.of(10, 10, 5), callback.rutas().stream().map(ruta -> ruta.stops().size()).toList());
    }

    @Test
    void loQueNoEntraEnLaFlotaVuelveSinAsignarPorCapacidad() {
        this.pedirPlanificacion(this.adapterMock(0), 35, 3);

        RutaPlanificacionCallbackRequest callback = this.callbackSimulado();
        assertEquals(30, callback.rutas().stream().mapToInt(ruta -> ruta.stops().size()).sum());
        assertEquals(5, callback.entregasNoAsignadas().size());
        assertEquals("Capacity exceeded", callback.entregasNoAsignadas().getFirst().reason());
    }

    // Las paradas de cada camión se numeran desde 1, que es lo que ordena el recorrido.
    @Test
    void cadaCamionNumeraSusParadasDesdeUno() {
        this.pedirPlanificacion(this.adapterMock(0), 6, 2);

        for (RutaPlanificadaDTO ruta : this.callbackSimulado().rutas()) {
            assertEquals(List.of(1, 2, 3, 4, 5, 6), ruta.stops().stream().map(parada -> parada.stopNumber()).toList());
        }
    }

    @Test
    void puedeDevolverEntregasSinAsignar() {
        this.pedirPlanificacion(this.adapterMock(2), 5, 2);

        RutaPlanificacionCallbackRequest callback = this.callbackSimulado();
        assertEquals(3, callback.rutas().stream().mapToInt(ruta -> ruta.stops().size()).sum());
        assertEquals(List.of("ENT-4", "ENT-5"),
                callback.entregasNoAsignadas().stream().map(EntregaNoAsignadaDTO::deliveryCode).toList());
        assertTrue(callback.fueExitoso());
    }

    @Test
    void conTodasSinAsignarNoArmaNingunaRuta() {
        this.pedirPlanificacion(this.adapterMock(3), 3, 2);

        RutaPlanificacionCallbackRequest callback = this.callbackSimulado();
        assertTrue(callback.rutas().isEmpty());
        assertEquals(3, callback.entregasNoAsignadas().size());
    }

    private void pedirPlanificacion(PlanificadorRutasExternoAdapter adapter, int entregas, int camiones) {
        List<PlanificacionExternaRequest.DeliveryRequest> lote = IntStream.rangeClosed(1, entregas)
                .mapToObj(i -> {
                    PlanificacionExternaRequest.DeliveryRequest entrega = new PlanificacionExternaRequest.DeliveryRequest();
                    entrega.setDeliveryCode("ENT-" + i);
                    entrega.setLatitude(-34.6);
                    entrega.setLongitude(-58.4);
                    entrega.setAddress("Una calle 1, CABA");
                    entrega.setWeightKg(10.0);
                    entrega.setVolumeM3(1.0);
                    return entrega;
                })
                .toList();
        List<PlanificacionExternaRequest.TruckRequest> flota = IntStream.rangeClosed(1, camiones)
                .mapToObj(i -> {
                    PlanificacionExternaRequest.TruckRequest camion = new PlanificacionExternaRequest.TruckRequest();
                    camion.setTruckId("CAMION-" + i);
                    camion.setWeightCapacityKg(1000.0);
                    camion.setVolumeCapacityM3(10.0);
                    return camion;
                })
                .toList();

        Map<String, DetalleEntregaPlanificada> detalles = new HashMap<>();
        lote.forEach(entrega -> detalles.put(entrega.getDeliveryCode(),
                new DetalleEntregaPlanificada(1L, List.of(1L), this.direccion(), 10.0, 1.0)));

        adapter.solicitarPlanificacion(new PlanificacionExternaRequest.WarehouseRequest(),
                new PlanificacionExternaRequest.TimeWindowRequest(), LocalDate.now().plusDays(1),
                flota, lote, detalles, 0);
    }

    @SuppressWarnings("unchecked")
    private RutaPlanificacionCallbackRequest callbackSimulado() {
        ArgumentCaptor<HttpEntity<String>> enviado = ArgumentCaptor.forClass(HttpEntity.class);
        verify(clienteRest).exchange(any(String.class), eq(HttpMethod.POST), enviado.capture(), eq(Void.class));
        return mapeador.readValue(enviado.getValue().getBody(), RutaPlanificacionCallbackRequest.class);
    }

    private Direccion direccion() {
        return new Direccion("Av. Amancio Alcorta", 2340, null, null, "Barracas", "CABA", "C1283", -34.64, -58.38);
    }
}
