package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.front.views.TarjetaDeDonacion;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DestacadosDeLaPortadaTest {

    private final DonacionesApiService donaciones = mock(DonacionesApiService.class);
    private final RelojMovible reloj = new RelojMovible();
    private final DestacadosDeLaPortada portada = new DestacadosDeLaPortada(donaciones, reloj);
    private final DestacadoResponse camperas = new DestacadoResponse(1L, 7L, "Camperas", "Se entregaron 5 unidades.",
            "Barracas", "/subidas/portada/a.jpg", LocalDateTime.now().minusDays(2), LocalDateTime.now());

    @Test
    void siDonacionesSeCaeLaPortadaSigueConLoUltimoQueTrajo() {
        when(donaciones.destacadosPublicos()).thenReturn(List.of(camperas));
        portada.tarjetas();
        reloj.avanzar(Duration.ofMinutes(10));
        when(donaciones.destacadosPublicos()).thenThrow(new IllegalStateException("donaciones no responde"));

        List<TarjetaDeDonacion> tarjetas = portada.tarjetas();

        assertEquals(List.of("/subidas/portada/a.jpg"), tarjetas.stream().map(TarjetaDeDonacion::imagen).toList());
    }

    @Test
    void sinNadaGuardadoYConDonacionesCaidoSalenLosEjemplos() {
        when(donaciones.destacadosPublicos()).thenThrow(new IllegalStateException("donaciones no responde"));

        assertEquals(TarjetaDeDonacion.DEL_CARRUSEL, portada.tarjetas());
    }

    @Test
    void noPreguntaEnCadaVisitaSinoCadaCincoMinutos() {
        when(donaciones.destacadosPublicos()).thenReturn(List.of(camperas));

        portada.tarjetas();
        portada.tarjetas();
        reloj.avanzar(Duration.ofMinutes(6));
        portada.tarjetas();

        verify(donaciones, times(2)).destacadosPublicos();
    }

    @Test
    void cuandoElAdminCambiaAlgoSeVuelveAPedir() {
        when(donaciones.destacadosPublicos()).thenReturn(List.of(camperas));

        portada.tarjetas();
        portada.olvidar();
        portada.fotosPorDonacion();

        verify(donaciones, times(2)).destacadosPublicos();
    }

    private static final class RelojMovible extends Clock {
        private Instant ahora = Instant.now();

        void avanzar(Duration cuanto) {
            ahora = ahora.plus(cuanto);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.systemDefault();
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }
}
