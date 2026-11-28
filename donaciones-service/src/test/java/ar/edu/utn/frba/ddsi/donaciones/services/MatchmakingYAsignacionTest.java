package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionAsignadaRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.NecesidadRankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingIndividualResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.OrigenEjecucion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.MatchmakingRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// Flujo 4: el ranking sale de las necesidades compatibles, y la persona administradora
// sólo puede confirmar una que el ranking proponga.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MatchmakingYAsignacionTest {

    @Autowired
    private MatchmakingService matchmakingService;
    @Autowired
    private EntidadBeneficiariaService entidadService;
    @Autowired
    private MatchmakingRepository matchmakingRepository;
    @Autowired
    private DonacionRepository donacionRepository;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubcategoriaRepository subcategoriaRepository;
    @Autowired
    private BienRepository bienRepository;
    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private NecesidadRepository necesidadRepository;

    @MockitoBean
    private DonacionesEventPublisher eventos;

    private Subcategoria sillas;
    private Donante ana;
    private Donacion diezSillas;
    private Necesidad sillasDelComedor;
    private Necesidad sillasDeLaEscuela;
    private Necesidad mesasDelHogar;

    @BeforeEach
    void cargar() {
        Categoria muebles = categoriaRepository.save(new Categoria("Muebles"));
        sillas = subcategoriaRepository.save(new Subcategoria("Sillas", muebles));
        Subcategoria mesas = subcategoriaRepository.save(new Subcategoria("Mesas", muebles));
        ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30111222"), null, null, new ContactoEmail("ana@example.com")));

        sillasDelComedor = necesidad("Sillas de madera", sillas, 30, entidad("Comedor Los Peques", "peques@example.com"));
        sillasDeLaEscuela = necesidad("Equipamiento para el aula", sillas, 30, entidad("Escuela N° 10", "escuela@example.com"));
        mesasDelHogar = necesidad("Mesas", mesas, 2, entidad("Hogar San José", "hogar@example.com"));
        diezSillas = donacion(10, "Silla de madera");
    }

    @Test
    void elRankingSoloProponeNecesidadesDeLaMismaSubcategoria() {
        RankingResponse ranking = matchmakingService.calcularRanking(diezSillas.getId());

        List<Long> propuestas = idsPropuestos(ranking);
        assertTrue(propuestas.contains(sillasDelComedor.getId()));
        assertTrue(propuestas.contains(sillasDeLaEscuela.getId()));
        assertFalse(propuestas.contains(mesasDelHogar.getId()));
        assertEquals(2, ranking.rankingsIndividuales().size());
    }

    @Test
    void laSimilitudTextualComparaElNombreDelBienConLaDescripcionDeLaNecesidad() {
        RankingIndividualResponse semantico = matchmakingService.calcularRanking(diezSillas.getId())
                .rankingsIndividuales().stream()
                .filter(ranking -> ranking.algoritmoId() == 1L)
                .findFirst().orElseThrow();

        assertEquals(sillasDelComedor.getId(), semantico.posiciones().getFirst().idNecesidad());
    }

    @Test
    void laCorridaPedidaPorElAdminQuedaComoManualYLaProgramadaComoAutomatica() {
        matchmakingService.calcularRanking(diezSillas.getId());
        assertEquals(OrigenEjecucion.MANUAL, matchmakingRepository.findUltimaByDonacion(diezSillas).orElseThrow().origen());

        matchmakingService.ejecutarFiltrador(OrigenEjecucion.AUTOMATICO);
        assertEquals(OrigenEjecucion.AUTOMATICO, matchmakingRepository.findUltimaByDonacion(diezSillas).orElseThrow().origen());
    }

    @Test
    void consultarUnSoloAlgoritmoNoPisaElRankingCompleto() {
        matchmakingService.calcularRanking(diezSillas.getId());

        matchmakingService.ejecutarAlgoritmoAsignacion(diezSillas.getId(), 2L);

        assertEquals(2, matchmakingService.getRankingAsignacion(diezSillas.getId()).rankingsIndividuales().size());
    }

    @Test
    void alAsignarLaDonacionQuedaEnCaminoALaNecesidadYSeAvisa() {
        entidadService.asignarDonacion(new DonacionAsignadaRequest(sillasDelComedor.getId(), diezSillas.getId()));

        assertTrue(donacionRepository.findById(diezSillas.getId()).orElseThrow().estaEn(EstadoDonacion.ASIGNACION_REALIZADA));
        Necesidad necesidad = necesidadRepository.findById(sillasDelComedor.getId()).orElseThrow();
        assertEquals(EstadoNecesidad.ABIERTA, necesidad.estado());
        assertEquals(10, necesidad.cantidadEnCamino());
        assertEquals(20, necesidad.cantidadPorAsignar());
        verify(eventos).publicarDonacionAsignada(any(), any());
    }

    @Test
    void noSePuedeAsignarANecesidadesDeOtraSubcategoria() {
        assertThrows(BusinessException.class, () -> entidadService.asignarDonacion(
                new DonacionAsignadaRequest(mesasDelHogar.getId(), diezSillas.getId())));

        assertTrue(donacionRepository.findById(diezSillas.getId()).orElseThrow().estaEn(EstadoDonacion.EN_DEPOSITO));
        verify(eventos, never()).publicarDonacionAsignada(any(), any());
    }

    @Test
    void unaNecesidadQueYaTieneTodoEnCaminoNoVuelveAlRanking() {
        Necesidad diezSillasDelHogar = necesidad("Sillas", sillas, 10, entidad("Hogar del Sur", "sur@example.com"));
        entidadService.asignarDonacion(new DonacionAsignadaRequest(diezSillasDelHogar.getId(), diezSillas.getId()));

        Donacion otrasSillas = donacion(5, "Silla plástica");
        assertFalse(idsPropuestos(matchmakingService.calcularRanking(otrasSillas.getId()))
                .contains(diezSillasDelHogar.getId()));
        assertThrows(BusinessException.class, () -> entidadService.asignarDonacion(
                new DonacionAsignadaRequest(diezSillasDelHogar.getId(), otrasSillas.getId())));
    }

    @Test
    void elAdminCambiaLosParametrosYDebenSumarUno() {
        matchmakingService.actualizarParametros(new ParametrosMatchmaking(0.5, 0.3, 0.2, 0.25));

        assertEquals(new ParametrosMatchmaking(0.5, 0.3, 0.2, 0.25), matchmakingService.parametros());
        assertThrows(BusinessException.class,
                () -> matchmakingService.actualizarParametros(new ParametrosMatchmaking(0.5, 0.5, 0.2, 0.1)));
        assertThrows(BusinessException.class,
                () -> matchmakingService.actualizarParametros(new ParametrosMatchmaking(0.4, 0.4, 0.2, 0d)));
    }

    private static List<Long> idsPropuestos(RankingResponse ranking) {
        return ranking.rankingsIndividuales().stream()
                .flatMap(r -> r.posiciones().stream())
                .map(NecesidadRankingResponse::idNecesidad)
                .distinct()
                .toList();
    }

    private Donacion donacion(double cantidad, String nombreDelBien) {
        Bien bien = bienRepository.save(new Bien(nombreDelBien, sillas));
        return donacionRepository.save(new Donacion(ana, nombreDelBien, sillas,
                List.of(new BienDonado(bien, cantidad, Unidad.UNIDADES, EstadoBien.USADO, null, null)), null, EstadoBien.USADO));
    }

    private Necesidad necesidad(String descripcion, Subcategoria subcategoria, double cantidad, EntidadBeneficiaria entidad) {
        Necesidad necesidad = new Necesidad(descripcion, subcategoria, cantidad, Unidad.UNIDADES, entidad);
        necesidad.hacerExtraordinaria("Inundación");
        return necesidadRepository.save(necesidad);
    }

    private EntidadBeneficiaria entidad(String razonSocial, String email) {
        return entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO, razonSocial,
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"), new ContactoEmail(email)));
    }
}
