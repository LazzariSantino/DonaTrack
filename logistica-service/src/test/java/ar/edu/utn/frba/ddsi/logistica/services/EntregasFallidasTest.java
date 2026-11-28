package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.services.impl.EntregaServiceImpl;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class EntregasFallidasTest {

    private final Entregas entregas = new Entregas();
    private final LogisticaEventPublisher eventos = mock(LogisticaEventPublisher.class);
    private EntregaService servicio;

    @BeforeEach
    void armar() {
        servicio = new EntregaServiceImpl(entregas, mock(CamionRepository.class), mock(RutaRepository.class), eventos);
    }

    @Test
    void administracionPuedeVerSoloLasEntregasNoRecibidas() {
        Entrega noRecibida = this.entregaNoRecibida(1L);
        this.entregaEnTraslado(2L);

        List<EntregaResponse> pedidas = servicio.getAll("NO_RECIBIDA");

        assertEquals(List.of(noRecibida.getId().toHexString()), pedidas.stream().map(EntregaResponse::id).toList());
        assertEquals(2, servicio.getAll(null).size());
        assertThrows(BusinessException.class, () -> servicio.getAll("INVENTADA"));
    }

    @Test
    void volverADepositoCierraLaEntregaYAvisaADonaciones() {
        Entrega entrega = this.entregaNoRecibida(1L);

        EntregaResponse respuesta = servicio.devolverADeposito(entrega.getId().toHexString());

        assertEquals("DEVUELTA_A_DEPOSITO", respuesta.estado());
        assertEquals(EstadoEntrega.DEVUELTA_A_DEPOSITO, entregas.findById(entrega.getId()).orElseThrow().getEstado());
        verify(eventos).encolarEntregaDevuelta(entrega);
        verify(eventos, never()).encolarEntregaCancelada(any());
    }

    @Test
    void reprogramarCierraLaEntregaYDejaLasDonacionesParaElProximoLote() {
        Entrega entrega = this.entregaNoRecibida(1L);

        EntregaResponse respuesta = servicio.reprogramar(entrega.getId().toHexString());

        assertEquals("CANCELADA", respuesta.estado());
        verify(eventos).encolarEntregaCancelada(entrega);
        verify(eventos, never()).encolarEntregaDevuelta(any());
    }

    @Test
    void unaEntregaYaRevisadaNoSeRevisaDeNuevo() {
        Entrega entrega = this.entregaNoRecibida(1L);
        String id = entrega.getId().toHexString();
        servicio.reprogramar(id);

        assertThrows(IllegalStateException.class, () -> servicio.devolverADeposito(id));
        assertThrows(IllegalStateException.class, () -> servicio.reprogramar(id));
        verify(eventos, times(1)).encolarEntregaCancelada(any());
        verify(eventos, never()).encolarEntregaDevuelta(any());
    }

    @Test
    void unaEntregaEnCaminoNoSePuedeDevolverNiReprogramar() {
        Entrega entrega = this.entregaEnTraslado(1L);
        String id = entrega.getId().toHexString();

        assertThrows(IllegalStateException.class, () -> servicio.devolverADeposito(id));
        assertThrows(IllegalStateException.class, () -> servicio.reprogramar(id));
    }

    private Entrega entregaEnTraslado(Long donacionId) {
        Entrega entrega = new Entrega(7L, new ObjectId());
        entrega.agregarDonacionId(donacionId);
        entrega.iniciarTraslado();
        return entregas.save(entrega);
    }

    private Entrega entregaNoRecibida(Long donacionId) {
        Entrega entrega = this.entregaEnTraslado(donacionId);
        entrega.marcarComoNoRecibida("La entidad estaba cerrada");
        return entregas.save(entrega);
    }

    private static class Entregas implements EntregaRepository {
        private final Map<ObjectId, Entrega> datos = new LinkedHashMap<>();

        public List<Entrega> findAll() { return new ArrayList<>(datos.values()); }
        public Optional<Entrega> findById(ObjectId id) { return Optional.ofNullable(datos.get(id)); }
        public Optional<Entrega> findByDonacionId(Long donacionId) {
            return datos.values().stream().filter(e -> e.getDonacionIds().contains(donacionId)).reduce((a, b) -> b);
        }
        public List<Entrega> findByEntidadBeneficiariaId(Long id) {
            return datos.values().stream().filter(e -> id.equals(e.getEntidadBeneficiariaId())).toList();
        }
        public Optional<Entrega> findByTokenDeSeguimiento(String token) {
            return datos.values().stream().filter(e -> token.equals(e.getTokenDeSeguimiento())).findFirst();
        }
        public Entrega save(Entrega entrega) {
            if (entrega.getId() == null) entrega.setId(new ObjectId());
            datos.put(entrega.getId(), entrega);
            return entrega;
        }
    }
}
