package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CicloDeVidaDeLaDonacionTest {

    private final Subcategoria fideos = new Subcategoria("Fideos secos", new Categoria("Alimentos"));

    @Test
    void naceEnDepositoYRecorreElCaminoHastaLaEntrega() {
        Donacion donacion = this.donacion(this.bien("Fideos", 100));
        assertTrue(donacion.estaEn(EstadoDonacion.EN_DEPOSITO));
        assertFalse(donacion.estaEnCamino());

        donacion.asignar();
        donacion.prepararParaEntregar();
        donacion.iniciarTraslado();
        assertTrue(donacion.estaEnCamino());

        donacion.confirmarEntrega();

        assertTrue(donacion.estaEn(EstadoDonacion.ENTREGADA));
        assertFalse(donacion.estaEnCamino());
        assertTrue(donacion.fechaDeEntrega().isPresent());
        assertEquals(List.of(EstadoDonacion.EN_DEPOSITO, EstadoDonacion.ASIGNACION_REALIZADA,
                        EstadoDonacion.LISTA_PARA_ENTREGAR, EstadoDonacion.EN_TRASLADO, EstadoDonacion.ENTREGADA),
                donacion.getHistorialEstados().stream().map(RegistroEstadoDonacion::estado).toList());
    }

    @Test
    void noSePuedeSaltearUnPaso() {
        Donacion donacion = this.donacion(this.bien("Fideos", 100));

        assertThrows(IllegalStateException.class, donacion::iniciarTraslado);
        assertThrows(IllegalStateException.class, donacion::confirmarEntrega);
        assertTrue(donacion.estaEn(EstadoDonacion.EN_DEPOSITO));
        assertEquals(1, donacion.getHistorialEstados().size());
    }

    @Test
    void entregadaOVencidaYaNoCambia() {
        Donacion entregada = this.donacion(this.bien("Fideos", 100));
        entregada.asignar();
        entregada.prepararParaEntregar();
        entregada.iniciarTraslado();
        entregada.confirmarEntrega();
        Donacion vencida = this.donacion(this.bien("Fideos", 100));
        vencida.marcarComoVencida();

        assertThrows(IllegalStateException.class, entregada::marcarComoVencida);
        assertThrows(IllegalStateException.class, () -> entregada.volverADeposito("Se devolvió"));
        assertThrows(IllegalStateException.class, vencida::asignar);
        assertFalse(vencida.fechaDeEntrega().isPresent());
    }

    @Test
    void laEntregaFallidaExigeMotivoYDespuesVuelveAlDepositoOSeReprograma() {
        Donacion aDeposito = this.enTraslado();
        assertThrows(IllegalArgumentException.class, () -> aDeposito.marcarEntregaFallida("  "));
        assertTrue(aDeposito.estaEn(EstadoDonacion.EN_TRASLADO));

        aDeposito.marcarEntregaFallida("  El comedor estaba cerrado  ");
        assertEquals("El comedor estaba cerrado", aDeposito.getEstadoActual().motivo());
        assertThrows(IllegalArgumentException.class, () -> aDeposito.volverADeposito(null));
        aDeposito.volverADeposito("No se pudo entregar");
        assertTrue(aDeposito.estaEn(EstadoDonacion.EN_DEPOSITO));

        Donacion reprogramada = this.enTraslado();
        reprogramada.marcarEntregaFallida("Nadie recibió");
        reprogramada.volverAPlanificar();
        assertTrue(reprogramada.estaEn(EstadoDonacion.ASIGNACION_REALIZADA));
    }

    @Test
    void unaListaParaEntregarPuedeVolverAPlanificarse() {
        Donacion donacion = this.donacion(this.bien("Fideos", 100));
        donacion.asignar();
        donacion.prepararParaEntregar();

        donacion.volverAPlanificar();

        assertTrue(donacion.estaEn(EstadoDonacion.ASIGNACION_REALIZADA));
    }

    @Test
    void alFraccionarSeLlevaLoPedidoYElRestoQuedaEnDeposito() {
        Donacion donacion = this.donacion(this.bien("Fideos", 60), this.bien("Fideos integrales", 40));

        Donacion fraccion = donacion.fraccionar(80);

        assertEquals(80, fraccion.cantBienesDonados());
        assertEquals(20, donacion.cantBienesDonados());
        assertEquals(2, fraccion.getBienes().size());
        assertEquals(1, donacion.getBienes().size());
        assertEquals("Fideos integrales", donacion.getBienes().getFirst().getBien().getDescripcion());
        assertTrue(fraccion.estaEn(EstadoDonacion.EN_DEPOSITO));
        assertEquals(donacion.getFechaVencimiento(), fraccion.getFechaVencimiento());
        assertEquals(donacion.getSubcategoria(), fraccion.getSubcategoria());
    }

    @Test
    void soloSeFraccionaEnDepositoYPorMenosDelTotal() {
        Donacion donacion = this.donacion(this.bien("Fideos", 100));

        assertThrows(IllegalArgumentException.class, () -> donacion.fraccionar(0));
        assertThrows(IllegalArgumentException.class, () -> donacion.fraccionar(100));
        donacion.asignar();
        assertThrows(IllegalStateException.class, () -> donacion.fraccionar(30));
        assertEquals(100, donacion.cantBienesDonados());
    }

    @Test
    void noSeCreaUnaDonacionSinBienes() {
        assertThrows(IllegalArgumentException.class, () -> new Donacion(null, null, fideos, List.of(),
                LocalDate.now().plusYears(1), null));
    }

    private Donacion enTraslado() {
        Donacion donacion = this.donacion(this.bien("Fideos", 100));
        donacion.asignar();
        donacion.prepararParaEntregar();
        donacion.iniciarTraslado();
        return donacion;
    }

    private BienDonado bien(String nombre, double cantidad) {
        return new BienDonado(new Bien(nombre, fideos), cantidad, Unidad.UNIDADES, null,
                LocalDate.now().plusYears(1), null);
    }

    private Donacion donacion(BienDonado... bienes) {
        return new Donacion(null, "Fideos", fideos, List.of(bienes), LocalDate.now().plusYears(1), null);
    }
}
