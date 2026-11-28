package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.mappers.RankingAsignacionMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.OrigenEjecucion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.AlgoritmoAsignacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.MatchmakingRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.impl.MatchmakingServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// El disparo responde enseguida: el cálculo queda en el executor del matchmaking, y no se
// lanza una segunda corrida mientras la primera no terminó.
class MatchmakingEnSegundoPlanoTest {

    private final List<Runnable> encoladas = new ArrayList<>();
    private final DonacionRepository donaciones = mock(DonacionRepository.class);
    private final MatchmakingService servicio = new MatchmakingServiceImpl(donaciones, mock(NecesidadRepository.class),
            mock(MatchmakingRepository.class), mock(AlgoritmoAsignacionRepository.class),
            mock(RankingAsignacionMapper.class), encoladas::add, mock(PlatformTransactionManager.class));

    @Test
    void elDisparoNoCalculaEnElHiloDeQuienLoPide() {
        assertTrue(servicio.ejecutarFiltradorEnSegundoPlano(OrigenEjecucion.MANUAL));

        assertEquals(1, encoladas.size());
        verify(donaciones, never()).findAllEnDeposito();
    }

    @Test
    void mientrasCorreUnaNoSeLanzaOtraYAlTerminarSePuedeVolverALanzar() {
        when(donaciones.findAllEnDeposito()).thenReturn(List.of());

        assertTrue(servicio.ejecutarFiltradorEnSegundoPlano(OrigenEjecucion.AUTOMATICO));
        assertFalse(servicio.ejecutarFiltradorEnSegundoPlano(OrigenEjecucion.MANUAL));
        assertEquals(1, encoladas.size());

        encoladas.getFirst().run();

        assertTrue(servicio.ejecutarFiltradorEnSegundoPlano(OrigenEjecucion.MANUAL));
        verify(donaciones).findAllEnDeposito();
    }

    @Test
    void informaSiHayUnaCorridaEnCursoHastaQueTermina() {
        when(donaciones.findAllEnDeposito()).thenReturn(List.of());
        assertFalse(servicio.estaEnCurso());

        servicio.ejecutarFiltradorEnSegundoPlano(OrigenEjecucion.MANUAL);
        assertTrue(servicio.estaEnCurso());

        encoladas.getFirst().run();
        assertFalse(servicio.estaEnCurso());
    }
}
