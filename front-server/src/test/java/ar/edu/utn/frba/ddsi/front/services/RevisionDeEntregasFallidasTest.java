package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RevisionDeEntregasFallidasTest {

    private final LogisticaApiService logisticaApi = mock(LogisticaApiService.class);
    private final DonacionesApiService donacionesApi = mock(DonacionesApiService.class);
    private final RevisionDeEntregasFallidas revision = new RevisionDeEntregasFallidas(logisticaApi, donacionesApi);

    @Test
    void siLaDonacionVienDeUnaEntregaSinRecibirSeDevuelveLaEntregaEnLogistica() {
        when(logisticaApi.entregaDeLaDonacion(7L)).thenReturn(this.entrega("NO_RECIBIDA"));

        revision.volverADeposito(7L, null, new HashSet<>());

        verify(logisticaApi).devolverADeposito("e1");
        verify(donacionesApi, never()).volverADeposito(anyLong(), any());
    }

    @Test
    void lasDonacionesDeUnaMismaEntregaLaDevuelvenUnaSolaVez() {
        when(logisticaApi.entregaDeLaDonacion(7L)).thenReturn(this.entrega("NO_RECIBIDA"));
        when(logisticaApi.entregaDeLaDonacion(8L)).thenReturn(this.entrega("NO_RECIBIDA"));
        Set<String> yaDevueltas = new HashSet<>();

        revision.volverADeposito(7L, null, yaDevueltas);
        revision.volverADeposito(8L, null, yaDevueltas);

        verify(logisticaApi, times(1)).devolverADeposito(anyString());
    }

    @Test
    void siLaDonacionNuncaSalioEnUnaEntregaSeVuelveADepositoEnDonaciones() {
        when(logisticaApi.entregaDeLaDonacion(7L)).thenThrow(new RecursoNoEncontradoException("sin entrega"));

        revision.volverADeposito(7L, "Se rompió el envase", new HashSet<>());

        verify(donacionesApi).volverADeposito(7L, "Se rompió el envase");
        verify(logisticaApi, never()).devolverADeposito(anyString());
    }

    @Test
    void siLaEntregaNoEstaSinRecibirSeVuelveADepositoEnDonaciones() {
        when(logisticaApi.entregaDeLaDonacion(7L)).thenReturn(this.entrega("ENTREGADA"));

        revision.volverADeposito(7L, "Vencida en el depósito", new HashSet<>());

        verify(donacionesApi).volverADeposito(7L, "Vencida en el depósito");
        verify(logisticaApi, never()).devolverADeposito(anyString());
    }

    @Test
    void siLogisticaNoRespondeNoSeCambiaLaDonacionPorFuera() {
        when(logisticaApi.entregaDeLaDonacion(7L)).thenThrow(new ServicioNoDisponibleException("caído", null));

        assertThrows(ServicioNoDisponibleException.class, () -> revision.volverADeposito(7L, "x", new HashSet<>()));

        verify(donacionesApi, never()).volverADeposito(anyLong(), any());
    }

    private EntregaResponse entrega(String estado) {
        return new EntregaResponse("e1", 9L, "c1", estado, "La entidad estaba cerrada", List.of(7L, 8L), null,
                List.of(), "token", LocalDateTime.now());
    }
}
