package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Frecuencia;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AlgoritmosDeAsignacionTest {

    private static final double DELTA = 0.0001;

    private final Subcategoria sillas = new Subcategoria("Sillas", new Categoria("Muebles"));
    private final AlgoritmoCompatibilidadSemantica semantico = new AlgoritmoCompatibilidadSemantica(0.4, 0.4, 0.2);
    private final AlgoritmoSubatendidos subatendidos = new AlgoritmoSubatendidos(0.5);

    @Test
    void elSemanticoDaElPuntajeMaximoSiElNombreLaCantidadYLaUrgenciaCoinciden() {
        Necesidad necesidad = this.extraordinaria("Silla", 30, this.entidad("Comedor"));

        assertEquals(1.0, this.puntajeSemantico(this.donacion("Silla", 30), necesidad), DELTA);
    }

    @Test
    void elSemanticoPenalizaIgualDonarDeMenosQueDeMas() {
        Necesidad necesidad = this.extraordinaria("Silla", 30, this.entidad("Comedor"));

        assertEquals(0.8, this.puntajeSemantico(this.donacion("Silla", 15), necesidad), DELTA);
        assertEquals(0.8, this.puntajeSemantico(this.donacion("Silla", 60), necesidad), DELTA);
    }

    @Test
    void elSemanticoLeDaMenosUrgenciaALaRecurrente() {
        Necesidad necesidad = this.extraordinaria("Silla", 30, this.entidad("Comedor"));
        necesidad.hacerRecurrente(new Frecuencia("Semanal", 7));

        assertEquals(0.9, this.puntajeSemantico(this.donacion("Silla", 30), necesidad), DELTA);
    }

    @Test
    void elSemanticoIgnoraMayusculasYAcentosAlCompararElTexto() {
        Necesidad necesidad = this.extraordinaria("SILLÓN", 30, this.entidad("Comedor"));

        assertEquals(1.0, this.puntajeSemantico(this.donacion("sillon", 30), necesidad), DELTA);
    }

    @Test
    void elSemanticoPrefiereLaNecesidadConLaDescripcionMasParecida() {
        EntidadBeneficiaria comedor = this.entidad("Comedor");
        Necesidad parecida = this.extraordinaria("Sillas de madera", 30, comedor);
        Necesidad distinta = this.extraordinaria("Mesas plegables", 30, comedor);

        Ranking ranking = semantico.obtenerRanking(this.donacion("Sillas de madera", 30), List.of(distinta, parecida));

        assertSame(parecida, ranking.scores().getFirst().necesidad());
        assertEquals(1, ranking.scores().getFirst().posicion());
        assertEquals(2, ranking.scores().get(1).posicion());
    }

    @Test
    void elRankingSeCortaEnLasDiezMejores() {
        EntidadBeneficiaria comedor = this.entidad("Comedor");
        List<Necesidad> doce = IntStream.rangeClosed(1, 12)
                .mapToObj(i -> this.extraordinaria("Silla", i * 5, comedor))
                .toList();

        Ranking ranking = semantico.obtenerRanking(this.donacion("Silla", 30), doce);

        assertEquals(10, ranking.scores().size());
        assertEquals(30, ranking.scores().getFirst().necesidad().getCantidadRequerida());
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
                ranking.scores().stream().map(ScoreNecesidad::posicion).toList());
    }

    @Test
    void sinCandidatasElRankingQuedaVacio() {
        assertEquals(0, semantico.obtenerRanking(this.donacion("Silla", 30), List.of()).scores().size());
    }

    @Test
    void losPesosDelSemanticoTienenQueSumarUno() {
        assertThrows(BusinessException.class, () -> semantico.configurarPesos(0.5, 0.5, 0.5));
        assertThrows(BusinessException.class, () -> semantico.configurarPesos(-0.2, 0.6, 0.6));
    }

    @Test
    void subatendidosPrefiereALaEntidadQueMenosRecibioEnElTrimestre() {
        EntidadBeneficiaria sinRecibir = this.entidad("Sin recibir");
        EntidadBeneficiaria conDos = this.entidad("Con dos");
        Necesidad deSinRecibir = this.extraordinaria("Silla", 30, sinRecibir);
        Necesidad deConDos = this.extraordinaria("Silla", 30, conDos);
        deConDos.agregarAsignacion(this.entregadaHace(10, 5));
        deConDos.agregarAsignacion(this.entregadaHace(10, 20));

        Ranking ranking = subatendidos.obtenerRanking(this.donacion("Silla", 30), List.of(deConDos, deSinRecibir));

        assertSame(deSinRecibir, ranking.scores().getFirst().necesidad());
        assertEquals(1.0, ranking.scores().getFirst().score(), DELTA);
        assertEquals(0.5, ranking.scores().get(1).score(), DELTA);
    }

    @Test
    void subatendidosNoCuentaLoEntregadoAntesDelTrimestre() {
        EntidadBeneficiaria comedor = this.entidad("Comedor");
        Necesidad necesidad = this.extraordinaria("Silla", 30, comedor);
        necesidad.agregarAsignacion(this.entregadaHace(10, 120));

        assertEquals(0, comedor.getCantidadDonacionesUltimoTrimestre());
        assertEquals(1.0, subatendidos.calcularScore(this.donacion("Silla", 30), necesidad), DELTA);
    }

    @Test
    void elFactorDeSuavizadoTieneQueSerPositivoYComoMuchoDiez() {
        assertThrows(BusinessException.class, () -> subatendidos.configurarSuavizado(0));
        assertThrows(BusinessException.class, () -> subatendidos.configurarSuavizado(11));
    }

    @Test
    void laInterseccionPromediaLosPuntajesYOrdenaDeMayorAMenor() {
        EntidadBeneficiaria comedor = this.entidad("Comedor");
        Necesidad frazadas = this.extraordinaria("Frazadas", 10, comedor);
        Necesidad sillas = this.extraordinaria("Silla", 10, comedor);
        ResultadoMatchmaking corrida = new ResultadoMatchmaking(null, OrigenEjecucion.MANUAL, List.of(
                new Ranking(semantico, List.of(new ScoreNecesidad(semantico, frazadas, 0.4),
                        new ScoreNecesidad(semantico, sillas, 0.9))),
                new Ranking(subatendidos, List.of(new ScoreNecesidad(subatendidos, frazadas, 1.0),
                        new ScoreNecesidad(subatendidos, sillas, 0.3)))));

        List<Coincidencia> coincidencias = corrida.coincidencias();

        assertEquals(2, coincidencias.size());
        assertSame(frazadas, coincidencias.getFirst().necesidad());
        assertEquals(0.7, coincidencias.getFirst().score(), DELTA);
        assertEquals(0.6, coincidencias.get(1).score(), DELTA);
    }

    private double puntajeSemantico(Donacion donacion, Necesidad necesidad) {
        return semantico.calcularScore(donacion, necesidad);
    }

    private EntidadBeneficiaria entidad(String nombre) {
        return new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO, nombre,
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"), new ContactoEmail("comedor@example.com"));
    }

    private Necesidad extraordinaria(String descripcion, double cantidad, EntidadBeneficiaria entidad) {
        Necesidad necesidad = new Necesidad(descripcion, sillas, cantidad, Unidad.UNIDADES, entidad);
        necesidad.hacerExtraordinaria("Inundación");
        return necesidad;
    }

    private Donacion donacion(String nombreDelBien, double cantidad) {
        return new Donacion(null, null, sillas,
                List.of(new BienDonado(new Bien(nombreDelBien, sillas), cantidad, Unidad.UNIDADES, EstadoBien.USADO, null, null)),
                null, EstadoBien.USADO);
    }

    private Donacion entregadaHace(double cantidad, int dias) {
        Donacion donacion = this.donacion("Silla", cantidad);
        donacion.asignar();
        donacion.prepararParaEntregar();
        donacion.iniciarTraslado();
        donacion.confirmarEntrega();
        donacion.getHistorialEstados().forEach(registro ->
                ReflectionTestUtils.setField(registro, "fecha", LocalDateTime.now().minusDays(dias)));
        return donacion;
    }
}
