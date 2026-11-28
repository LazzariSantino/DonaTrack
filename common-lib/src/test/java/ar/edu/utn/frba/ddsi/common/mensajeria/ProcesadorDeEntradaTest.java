package ar.edu.utn.frba.ddsi.common.mensajeria;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcesadorDeEntradaTest {

    @SuppressWarnings("unchecked")
    private final BandejaDeEntrada<MensajeEntrante> bandeja = mock(BandejaDeEntrada.class);
    private final ManejadoresDeEventos manejadores = mock(ManejadoresDeEventos.class);
    private final ProcesadorDeEntrada procesador = new ProcesadorDeEntrada(bandeja, manejadores, null, null,
            5, Duration.ofSeconds(1), Duration.ofMinutes(1));

    @Test
    void siLaVueltaSaleLlenaSigueConLaSiguienteSinEsperar() {
        List<MensajeEntrante> todos = IntStream.range(0, 120).mapToObj(i -> mock(MensajeEntrante.class)).toList();
        when(bandeja.pendientes(anyInt()))
                .thenReturn(new ArrayList<>(todos.subList(0, 50)))
                .thenReturn(new ArrayList<>(todos.subList(50, 100)))
                .thenReturn(new ArrayList<>(todos.subList(100, 120)));

        procesador.procesarPendientes();

        verify(bandeja, times(3)).pendientes(50);
        verify(bandeja, times(120)).registrarFallo(any(), anyString(), eq(Duration.ZERO), eq(true));
    }

    @Test
    void conMenosDeUnaVueltaProcesaUnaSolaVez() {
        when(bandeja.pendientes(anyInt())).thenReturn(new ArrayList<>(List.of(mock(MensajeEntrante.class))));

        procesador.procesarPendientes();

        verify(bandeja, times(1)).pendientes(50);
    }

    @Test
    void siNoPuedeLeerLaBandejaEsperaALaProximaVuelta() {
        when(bandeja.pendientes(anyInt())).thenThrow(new IllegalStateException("sin base"));

        procesador.procesarPendientes();

        verify(bandeja, times(1)).pendientes(50);
        assertEquals(0, mockingDetails(manejadores).getInvocations().size());
    }
}
