package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Direccion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.ReceptorUbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.ChoferRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.SolicitudPlanificacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.impl.CamionServiceImpl;
import ar.edu.utn.frba.ddsi.logistica.services.impl.RutaServiceImpl;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class DescarteDeRutasTest {

    private final Camiones camiones = new Camiones();
    private final Rutas rutas = new Rutas();
    private final Entregas entregas = new Entregas();
    private final LogisticaEventPublisher eventos = mock(LogisticaEventPublisher.class);

    private RutaServiceImpl rutaService;
    private CamionServiceImpl camionService;
    private Camion camion;
    private Camion otroCamion;

    @BeforeEach
    void armar() {
        rutaService = new RutaServiceImpl(rutas, camiones, entregas, mock(SolicitudPlanificacionRepository.class), eventos);
        camionService = new CamionServiceImpl(camiones, rutas, mock(ReceptorUbicacionCamion.class), mock(ChoferRepository.class));
        camion = camiones.save(new Camion("AA123BB", "Iveco", "Daily", 10.0, 2.5, 3000.0));
        otroCamion = camiones.save(new Camion("CC456DD", "Ford", "Cargo", 12.0, 2.8, 4000.0));
    }

    @Test
    void descartarUnaRutaPlanificadaCancelaSusEntregasParaReplanificarlas() {
        Ruta ruta = this.rutaPlanificadaCon(2);

        rutaService.descartar(ruta.getId().toHexString());

        assertTrue(rutas.findById(ruta.getId()).isEmpty());
        assertTrue(entregas.findAll().stream().allMatch(e -> e.getEstado() == EstadoEntrega.CANCELADA));
        verify(eventos, times(2)).encolarEntregaCancelada(any());
    }

    @Test
    void unaRutaQueYaSalioNoSeDescarta() {
        Ruta ruta = this.rutaPlanificadaCon(1);
        rutaService.iniciarRuta(ruta.getId().toHexString());

        assertThrows(ConflictException.class, () -> rutaService.descartar(ruta.getId().toHexString()));
        assertTrue(rutas.findById(ruta.getId()).isPresent());
        verify(eventos, never()).encolarEntregaCancelada(any());
    }

    @Test
    void laModificacionDelCamionNoRepiteUnaPatente() {
        String id = otroCamion.getIdCamion().toHexString();

        assertThrows(ConflictException.class, () -> camionService.update(id,
                new CamionUpdateRequest(null, "AA123BB", "Ford", "Cargo", 12.0, 2.8, 4000.0)));
        assertEquals("CC457DD", camionService.update(id,
                new CamionUpdateRequest(null, " CC457DD ", "Ford", "Cargo", 12.0, 2.8, 4000.0)).patente());
    }

    @Test
    void elIdDelCuerpoTieneQueCoincidirConElDeLaUrl() {
        assertThrows(BusinessException.class, () -> camionService.update(otroCamion.getIdCamion().toHexString(),
                new CamionUpdateRequest(camion.getIdCamion().toHexString(), "CC456DD", "Ford", "Cargo", 12.0, 2.8, 4000.0)));
    }

    private Ruta rutaPlanificadaCon(int paradas) {
        Ruta ruta = new Ruta(camion.getIdCamion(), LocalDate.now().plusDays(1));
        for (int i = 0; i < paradas; i++) {
            Entrega entrega = new Entrega(7L + i, camion.getIdCamion());
            entrega.agregarDonacionId(100L + i);
            entregas.save(entrega);
            ruta.agregarDestino(new Destino(new Direccion("Mitre", 100 + i, null, null, "Barracas", "CABA", "1000", null, null),
                    entrega.getId()));
        }
        return rutas.save(ruta);
    }

    private static class Camiones implements CamionRepository {
        private final Map<ObjectId, Camion> datos = new LinkedHashMap<>();

        public List<Camion> findAll() { return new ArrayList<>(datos.values()); }
        public Optional<Camion> findById(ObjectId id) { return Optional.ofNullable(datos.get(id)); }
        public Camion save(Camion camion) {
            if (camion.getIdCamion() == null) camion.setIdCamion(new ObjectId());
            datos.put(camion.getIdCamion(), camion);
            return camion;
        }
        public void delete(Camion camion) { datos.remove(camion.getIdCamion()); }
        public boolean existsByPatente(String patente) { return findByPatente(patente).isPresent(); }
        public Optional<Camion> findByPatente(String patente) {
            return datos.values().stream().filter(c -> c.getPatente().equals(patente)).findFirst();
        }
    }

    private static class Rutas implements RutaRepository {
        private final Map<ObjectId, Ruta> datos = new LinkedHashMap<>();

        public List<Ruta> findAll() { return new ArrayList<>(datos.values()); }
        public Optional<Ruta> findById(ObjectId id) { return Optional.ofNullable(datos.get(id)); }
        public Optional<Ruta> findByEntregaPendiente(ObjectId entregaId) {
            return datos.values().stream().filter(r -> r.tienePendiente(entregaId)).findFirst();
        }
        public boolean existsEnCursoDeCamion(ObjectId camionId) {
            return datos.values().stream().anyMatch(r -> camionId.equals(r.getCamionId()) && r.estaEnCurso());
        }
        public Optional<Ruta> findActivaDeCamion(ObjectId camionId) {
            return datos.values().stream().filter(r -> camionId.equals(r.getCamionId()) && !r.estaCompletada()).findFirst();
        }
        public List<Ruta> findDeCamion(ObjectId camionId) {
            return datos.values().stream().filter(r -> camionId.equals(r.getCamionId())).toList();
        }
        public Ruta save(Ruta ruta) {
            if (ruta.getId() == null) ruta.setId(new ObjectId());
            datos.put(ruta.getId(), ruta);
            return ruta;
        }
        public void delete(Ruta ruta) { datos.remove(ruta.getId()); }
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
