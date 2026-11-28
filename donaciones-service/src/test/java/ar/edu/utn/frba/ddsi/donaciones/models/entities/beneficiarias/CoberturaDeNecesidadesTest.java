package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Flujos 2 y 7: la cobertura se mide con lo recibido. La extraordinaria concluye al
// cubrirse; la recurrente vuelve a pedir la cantidad objetivo al empezar cada período.
class CoberturaDeNecesidadesTest {

    private Subcategoria sillas;
    private EntidadBeneficiaria comedor;

    @BeforeEach
    void preparar() {
        sillas = new Subcategoria("Sillas", new Categoria("Muebles"));
        comedor = new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO, "Comedor Los Peques",
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"), new ContactoEmail("peques@example.com"));
    }

    @Test
    void recienPublicadaEstaAbiertaYSinCobertura() {
        Necesidad necesidad = this.extraordinaria(30);

        assertEquals(EstadoNecesidad.ABIERTA, necesidad.estado());
        assertEquals(0, necesidad.porcentajeCobertura());
        assertEquals(30, necesidad.cantidadFaltante());
        assertEquals(30, necesidad.cantidadPorAsignar());
        assertEquals("Inundación en el comedor", necesidad.getMotivo());
        assertNull(necesidad.proximaRenovacion());
    }

    @Test
    void loAsignadoQueTodaviaNoLlegoNoCubrePeroNoSeVuelveAOfrecer() {
        Necesidad necesidad = this.extraordinaria(30);
        necesidad.agregarAsignacion(this.enCamino(10));

        assertEquals(EstadoNecesidad.ABIERTA, necesidad.estado());
        assertEquals(0, necesidad.porcentajeCobertura());
        assertEquals(30, necesidad.cantidadFaltante());
        assertEquals(10, necesidad.cantidadEnCamino());
        assertEquals(20, necesidad.cantidadPorAsignar());
    }

    @Test
    void loAsignadoEsLoRecibidoMasLoQueVieneEnCaminoYNoCuentaLoVencido() {
        Necesidad necesidad = this.extraordinaria(30);
        necesidad.agregarAsignacion(this.recibidaHace(6, 1));
        necesidad.agregarAsignacion(this.enCamino(10));
        Donacion vencida = this.enCamino(4);
        vencida.marcarComoVencida();
        necesidad.agregarAsignacion(vencida);

        assertEquals(16, necesidad.cantidadAsignada());
        assertEquals(6, necesidad.cantidadRecibida());
        assertEquals(24, necesidad.cantidadFaltante());
        assertEquals(14, necesidad.cantidadPorAsignar());
        assertEquals(20, necesidad.porcentajeCobertura());
    }

    @Test
    void unaEntregaParcialDejaLoQueFaltaYLaNecesidadSigueAbierta() {
        Necesidad necesidad = this.extraordinaria(30);
        necesidad.agregarAsignacion(this.recibidaHace(6, 1));

        assertEquals(EstadoNecesidad.PARCIALMENTE_CUBIERTA, necesidad.estado());
        assertEquals(6, necesidad.cantidadRecibida());
        assertEquals(20, necesidad.porcentajeCobertura());
        assertEquals(24, necesidad.cantidadFaltante());
        assertTrue(necesidad.admiteAsignaciones());
    }

    @Test
    void laExtraordinariaSatisfechaNoVuelveAPedirAunquePaseElTiempo() {
        Necesidad necesidad = this.extraordinaria(30);
        necesidad.agregarAsignacion(this.recibidaHace(30, 40));

        assertEquals(EstadoNecesidad.SATISFECHA, necesidad.estado());
        assertEquals(100, necesidad.porcentajeCobertura());
        assertEquals(0, necesidad.cantidadFaltante());
        assertFalse(necesidad.admiteAsignaciones());
    }

    @Test
    void laRecurrenteVuelveAPedirLaCantidadAlEmpezarElPeriodoSiguiente() {
        Necesidad necesidad = this.recurrenteSemanal(100);
        necesidad.agregarAsignacion(this.recibidaHace(100, 0));
        assertEquals(EstadoNecesidad.SATISFECHA, necesidad.estado());

        // Arrancó hace 8 días: el período vigente empezó ayer y lo recibido hace 3 días
        // cubrió el período anterior.
        LocalDateTime hace8Dias = LocalDateTime.now().minusDays(8);
        ReflectionTestUtils.setField(necesidad, "fechaInicio", hace8Dias);
        this.entregadaHace(necesidad.getAsignaciones().getFirst().getDonacion(), 3);

        assertEquals(EstadoNecesidad.ABIERTA, necesidad.estado());
        assertEquals(0, necesidad.porcentajeCobertura());
        assertEquals(100, necesidad.cantidadFaltante());
        assertTrue(necesidad.admiteAsignaciones());
        assertEquals(100, necesidad.cantidadRecibidaEnElPeriodoAnterior());
        assertEquals(hace8Dias.plusDays(7), necesidad.inicioDelPeriodo());
        assertEquals(hace8Dias.plusDays(14), necesidad.proximaRenovacion());
        assertNull(necesidad.getMotivo());
    }

    @Test
    void cuentaEnElPeriodoEnQueLlegaYNoEnElQueSeAsigno() {
        Necesidad necesidad = this.recurrenteSemanal(100);
        LocalDateTime hace8Dias = LocalDateTime.now().minusDays(8);
        ReflectionTestUtils.setField(necesidad, "fechaInicio", hace8Dias);
        necesidad.agregarAsignacion(this.recibidaHace(40, 0));
        ReflectionTestUtils.setField(necesidad.getAsignaciones().getFirst(), "fechaDeAsignacion",
                LocalDateTime.now().minusDays(3));

        assertEquals(40, necesidad.cantidadRecibida());
        assertEquals(0, necesidad.cantidadRecibidaEnElPeriodoAnterior());
    }

    @Test
    void enElPrimerPeriodoNoHayPeriodoAnterior() {
        Necesidad necesidad = this.recurrenteSemanal(100);

        assertNull(necesidad.cantidadRecibidaEnElPeriodoAnterior());
    }

    @Test
    void unaDonacionVencidaNoCuentaComoEnCamino() {
        Necesidad necesidad = this.extraordinaria(30);
        Donacion vencida = this.enCamino(10);
        vencida.marcarComoVencida();
        necesidad.agregarAsignacion(vencida);

        assertEquals(0, necesidad.cantidadEnCamino());
        assertEquals(30, necesidad.cantidadPorAsignar());
    }

    @Test
    void laUrgenciaDependeDelTipo() {
        assertEquals(1d, this.extraordinaria(30).getTipo().urgencia());
        assertEquals(0.5d, this.recurrenteSemanal(100).getTipo().urgencia());
    }

    @Test
    void laRecurrenteListaCadaPeriodoCerradoConLoQueRecibioYSiSeCompleto() {
        Necesidad necesidad = this.recurrenteSemanal(100);
        ReflectionTestUtils.setField(necesidad, "fechaInicio", LocalDateTime.now().minusDays(15));
        necesidad.agregarAsignacion(this.recibidaHace(100, 12));
        necesidad.agregarAsignacion(this.recibidaHace(30, 5));

        List<PeriodoCumplido> periodos = necesidad.periodosAnteriores();

        assertEquals(2, periodos.size());
        assertEquals(30, periodos.get(0).recibido());
        assertFalse(periodos.get(0).completo());
        assertEquals(100, periodos.get(1).recibido());
        assertTrue(periodos.get(1).completo());
        assertFalse(necesidad.esPasada());
    }

    @Test
    void laExtraordinariaCubiertaPasaAlHistorialConLaFechaDeLaUltimaEntrega() {
        Necesidad necesidad = this.extraordinaria(30);
        necesidad.agregarAsignacion(this.recibidaHace(10, 4));
        necesidad.agregarAsignacion(this.recibidaHace(20, 2));

        assertTrue(necesidad.esPasada());
        assertEquals(LocalDateTime.now().minusDays(2).toLocalDate(), necesidad.fechaDeCierre().orElseThrow().toLocalDate());
        assertTrue(necesidad.periodosAnteriores().isEmpty());
    }

    @Test
    void laQueSeCerroPasaAlHistorialConLaFechaDeCierre() {
        Necesidad necesidad = this.recurrenteSemanal(100);
        LocalDateTime ayer = LocalDateTime.now().minusDays(1);
        necesidad.darDeBaja(ayer);

        assertTrue(necesidad.esPasada());
        assertEquals(ayer, necesidad.fechaDeCierre().orElseThrow());
    }

    private Necesidad extraordinaria(double cantidad) {
        Necesidad necesidad = new Necesidad("Sillas para el comedor", sillas, cantidad, Unidad.UNIDADES, comedor);
        necesidad.hacerExtraordinaria("Inundación en el comedor");
        return necesidad;
    }

    private Necesidad recurrenteSemanal(double cantidad) {
        Necesidad necesidad = new Necesidad("Fideos para el comedor", sillas, cantidad, Unidad.UNIDADES, comedor);
        necesidad.hacerRecurrente(new Frecuencia("Semanal", 7));
        return necesidad;
    }

    private Donacion enCamino(double cantidad) {
        Donacion donacion = this.donacionDe(cantidad);
        donacion.asignar();
        return donacion;
    }

    private Donacion recibidaHace(double cantidad, int dias) {
        Donacion donacion = this.enCamino(cantidad);
        donacion.prepararParaEntregar();
        donacion.iniciarTraslado();
        donacion.confirmarEntrega();
        this.entregadaHace(donacion, dias);
        return donacion;
    }

    private void entregadaHace(Donacion donacion, int dias) {
        ReflectionTestUtils.setField(donacion.getEstadoActual(), "fecha", LocalDateTime.now().minusDays(dias));
    }

    private Donacion entregada(Donacion donacion) {
        donacion.asignar();
        donacion.prepararParaEntregar();
        donacion.iniciarTraslado();
        donacion.confirmarEntrega();
        return donacion;
    }

    private Donacion donacionDe(double cantidad) {
        PersonaHumana ana = new PersonaHumana("Ana", "Suárez", null, new Documento(TipoDocumento.DNI, "30111222"),
                null, null, new ContactoEmail("ana@example.com"));
        return new Donacion(ana, "Sillas", sillas,
                List.of(new BienDonado(new Bien("Silla", sillas), cantidad, Unidad.UNIDADES, EstadoBien.USADO, null, null)),
                null, EstadoBien.USADO);
    }
}
