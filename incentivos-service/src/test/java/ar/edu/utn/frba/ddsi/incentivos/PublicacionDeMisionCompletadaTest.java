package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeSalida;
import ar.edu.utn.frba.ddsi.incentivos.events.IncentivosEventPublisher;
import ar.edu.utn.frba.ddsi.incentivos.events.dto.MisionCompletadaEvent;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mensajeria.MensajeSalienteDeIncentivos;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.MisionCompletada;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaHabilDonador;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PublicacionDeMisionCompletadaTest {

    @Test
    @SuppressWarnings("unchecked")
    void unaMisionQueTodaviaNoApuntaASuInsigniaSePublicaSinInsignia() {
        BandejaDeSalida<MensajeSalienteDeIncentivos> bandeja = mock(BandejaDeSalida.class);
        IncentivosEventPublisher publicador = new IncentivosEventPublisher(bandeja, "mision", "categoria",
                new SimpleMeterRegistry());
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        categoria.agregarMisiones(new Mision("Volumen", "Volumen", 20, new EstrategiaHabilDonador()));
        Donante ana = new Donante(1L, "Ana", null, categoria);
        MisionCompletada completada = ana.completarMisionActual(YearMonth.of(2026, 3));

        publicador.publicarMisionCompletada(ana, completada, "EMAIL", "ana@example.com");

        ArgumentCaptor<Object> evento = ArgumentCaptor.forClass(Object.class);
        verify(bandeja).guardar(eq("mision"), evento.capture());
        assertEquals("Volumen", ((MisionCompletadaEvent) evento.getValue()).nombreMision());
        assertNull(((MisionCompletadaEvent) evento.getValue()).idInsignia());
        assertTrue(ana.getInsignias().isEmpty());
    }
}
