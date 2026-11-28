package ar.edu.utn.frba.ddsi.logistica.models;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.FotoEntrega;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntregaTest {

    @Test
    void soloEstaEnTrasladoMientrasElCamionLaLleva() {
        Entrega entrega = new Entrega(1L, new ObjectId());
        assertFalse(entrega.estaEnTraslado());

        entrega.iniciarTraslado();
        assertTrue(entrega.estaEnTraslado());

        entrega.confirmarRecepcion(List.of("/subidas/entregas/1/foto.jpg"));
        assertFalse(entrega.estaEnTraslado());
    }

    @Test
    void laRecepcionSeConfirmaConLasFotosDeLoQueLlego() {
        Entrega entrega = new Entrega(1L, new ObjectId());
        entrega.iniciarTraslado();

        entrega.confirmarRecepcion(List.of(" /subidas/entregas/1/a.jpg ", "/subidas/entregas/1/b.jpg"));

        assertEquals(EstadoEntrega.ENTREGADA, entrega.getEstado());
        assertEquals(List.of("/subidas/entregas/1/a.jpg", "/subidas/entregas/1/b.jpg"),
                entrega.getFotos().stream().map(FotoEntrega::getUrl).toList());
    }

    @Test
    void sinFotosNoSePuedeConfirmarLaRecepcion() {
        Entrega entrega = new Entrega(1L, new ObjectId());
        entrega.iniciarTraslado();

        assertThrows(IllegalArgumentException.class, () -> entrega.confirmarRecepcion(List.of()));
        assertThrows(IllegalArgumentException.class, () -> entrega.confirmarRecepcion(null));
        assertThrows(IllegalArgumentException.class, () -> entrega.confirmarRecepcion(Arrays.asList(" ", null)));

        assertTrue(entrega.estaEnTraslado());
        assertTrue(entrega.getFotos().isEmpty());
    }

    @Test
    void soloSeConfirmaUnaEntregaEnTraslado() {
        Entrega entrega = new Entrega(1L, new ObjectId());

        assertThrows(IllegalStateException.class, () -> entrega.confirmarRecepcion(List.of("/subidas/a.jpg")));
    }

    @Test
    void laFechaDelEstadoEsLaDelUltimoCambio() {
        Entrega entrega = new Entrega(1L, new ObjectId());
        LocalDateTime alCrearla = entrega.fechaDelEstadoActual();

        entrega.iniciarTraslado();

        assertFalse(entrega.fechaDelEstadoActual().isBefore(alCrearla));
        assertTrue(entrega.getHistorialEstados().getLast().getTimestamp().equals(entrega.fechaDelEstadoActual()));
    }
    @Test
    void unaEntregaNoRecibidaSeDevuelveADepositoYQuedaCerrada() {
        Entrega entrega = this.noRecibida();

        entrega.devolverADeposito();

        assertEquals(EstadoEntrega.DEVUELTA_A_DEPOSITO, entrega.getEstado());
        assertThrows(IllegalStateException.class, entrega::reprogramar);
        assertThrows(IllegalStateException.class, entrega::devolverADeposito);
    }

    @Test
    void unaEntregaNoRecibidaSeReprogramaYQuedaCerrada() {
        Entrega entrega = this.noRecibida();

        entrega.reprogramar();

        assertEquals(EstadoEntrega.CANCELADA, entrega.getEstado());
        assertThrows(IllegalStateException.class, entrega::devolverADeposito);
    }

    @Test
    void soloSeRevisaUnaEntregaNoRecibida() {
        Entrega entrega = new Entrega(1L, new ObjectId());
        entrega.iniciarTraslado();

        assertThrows(IllegalStateException.class, entrega::devolverADeposito);
        assertThrows(IllegalStateException.class, entrega::reprogramar);
    }

    private Entrega noRecibida() {
        Entrega entrega = new Entrega(1L, new ObjectId());
        entrega.iniciarTraslado();
        entrega.marcarComoNoRecibida("La entidad estaba cerrada");
        return entrega;
    }
}
