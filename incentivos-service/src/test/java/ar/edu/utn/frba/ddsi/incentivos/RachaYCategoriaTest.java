package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.BienDonado;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Unidad;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaDonacionExitosa;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaMision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaRacha;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RachaYCategoriaTest {

    private static Mision mision(String nombre, int objetivo, EstrategiaMision estrategia) {
        Mision mision = new Mision(nombre, nombre, objetivo, estrategia);
        mision.setInsignia(new Insignia("Insignia " + nombre, null, null));
        return mision;
    }

    private static CargaDonacion carga(long id, LocalDateTime fecha) {
        CargaDonacion carga = new CargaDonacion(id, "carga", fecha);
        carga.agregarBienes(List.of(new BienDonado(1, Unidad.UNIDADES, 1L, 11L)));
        return carga;
    }

    private static Donante donanteConRacha(int objetivo) {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        categoria.agregarMisiones(mision("Racha", objetivo, new EstrategiaRacha()));
        return new Donante(1L, "Ana", null, categoria);
    }

    private static void ultimaActualizacionHace(Donante donante, int meses) {
        ReflectionTestUtils.setField(donante.getProgresoMisionActual(),
                "fechaUltimaActualizacion", LocalDateTime.now().minusMonths(meses));
    }

    @Test
    void dosCargasEnElMismoMesCuentanUnaSolaVez() {
        Donante donante = donanteConRacha(3);
        LocalDateTime ahora = LocalDateTime.now();

        donante.registrarNuevaDonacion(carga(1L, ahora));
        donante.registrarNuevaDonacion(carga(2L, ahora));

        assertEquals(1, donante.obtenerProgresoActual());
    }

    @Test
    void unaCargaEnElMesSiguienteSumaALaRacha() {
        Donante donante = donanteConRacha(3);
        LocalDateTime ahora = LocalDateTime.now();

        donante.registrarNuevaDonacion(carga(1L, ahora));
        ultimaActualizacionHace(donante, 1);
        donante.registrarNuevaDonacion(carga(2L, ahora));

        assertEquals(2, donante.obtenerProgresoActual());
    }

    @Test
    void cargasDeMesesSeguidosProcesadasTardeCuentanPorElMesDeLaCarga() {
        Donante donante = donanteConRacha(5);
        LocalDateTime ahora = LocalDateTime.now();

        donante.registrarNuevaDonacion(carga(1L, ahora.minusMonths(2)));
        donante.registrarNuevaDonacion(carga(2L, ahora.minusMonths(1)));
        donante.registrarNuevaDonacion(carga(3L, ahora));

        assertEquals(3, donante.obtenerProgresoActual());
    }

    @Test
    void saltearUnMesReiniciaLaRachaDesdeLaNuevaCarga() {
        Donante donante = donanteConRacha(5);
        LocalDateTime ahora = LocalDateTime.now();
        donante.registrarNuevaDonacion(carga(1L, ahora));
        ultimaActualizacionHace(donante, 1);
        donante.registrarNuevaDonacion(carga(2L, ahora));
        assertEquals(2, donante.obtenerProgresoActual());

        ultimaActualizacionHace(donante, 2);
        donante.registrarNuevaDonacion(carga(3L, ahora));

        assertEquals(1, donante.obtenerProgresoActual());
    }

    @Test
    void elPasoDelTiempoCortaLaRachaRecienConDosMesesSinDonar() {
        Donante donante = donanteConRacha(5);
        donante.registrarNuevaDonacion(carga(1L, LocalDateTime.now()));

        ultimaActualizacionHace(donante, 1);
        donante.evaluarRachaPorPasoDelTiempo();
        assertEquals(1, donante.obtenerProgresoActual());

        ultimaActualizacionHace(donante, 2);
        donante.evaluarRachaPorPasoDelTiempo();
        assertEquals(0, donante.obtenerProgresoActual());
    }

    @Test
    void elPasoDelTiempoNoTocaUnaRachaYaCompletada() {
        Donante donante = donanteConRacha(1);
        donante.registrarNuevaDonacion(carga(1L, LocalDateTime.now()));
        assertTrue(donante.getProgresoMisionActual().estaCompletada());

        ultimaActualizacionHace(donante, 3);
        donante.evaluarRachaPorPasoDelTiempo();

        assertEquals(1, donante.obtenerProgresoActual());
    }

    @Test
    void completarLaUltimaMisionDeLaCategoriaPasaALaSiguienteConSuPrimeraMision() {
        CategoriaDonante sostenedor = new CategoriaDonante("Sostenedor", null);
        sostenedor.agregarMisiones(mision("Cinco entregas", 5, new EstrategiaDonacionExitosa()));
        CategoriaDonante colaborador = new CategoriaDonante("Colaborador", sostenedor);
        colaborador.agregarMisiones(
                mision("Primera entrega", 1, new EstrategiaDonacionExitosa()),
                mision("Tres entregas", 3, new EstrategiaDonacionExitosa()));
        Donante donante = new Donante(1L, "Ana", null, colaborador);
        YearMonth periodo = YearMonth.now();

        donante.registrarDonacionEntregada(10L, 7L, periodo);
        donante.completarMisionActual(periodo);
        assertEquals("Colaborador", donante.getCategoriaActual().getNombre());
        assertEquals("Tres entregas", donante.getProgresoMisionActual().getMision().getNombre());
        assertEquals(0, donante.obtenerProgresoActual());

        for (long id = 11L; id <= 13L; id++) {
            donante.registrarDonacionEntregada(id, 7L, periodo);
        }
        assertTrue(donante.getProgresoMisionActual().estaCompletada());
        donante.completarMisionActual(periodo);

        assertEquals("Sostenedor", donante.getCategoriaActual().getNombre());
        assertEquals("Cinco entregas", donante.getProgresoMisionActual().getMision().getNombre());
        assertEquals(0, donante.obtenerProgresoActual());
        assertEquals(2, donante.cantidadInsigniasObtenidas());
        assertEquals(2, donante.misionesCompletadasEn(colaborador).size());
    }

    @Test
    void alTerminarLaUltimaCategoriaSeQuedaEnEllaSinMisionEnCurso() {
        CategoriaDonante embajador = new CategoriaDonante("Embajador", null);
        embajador.agregarMisiones(mision("Primera entrega", 1, new EstrategiaDonacionExitosa()));
        Donante donante = new Donante(1L, "Ana", null, embajador);
        YearMonth periodo = YearMonth.now();

        donante.registrarDonacionEntregada(10L, 7L, periodo);
        donante.completarMisionActual(periodo);

        assertEquals("Embajador", donante.getCategoriaActual().getNombre());
        assertNull(donante.getProgresoMisionActual());
        assertEquals(1, donante.cantidadMisionesCompletadas());
    }

    @Test
    void unaCategoriaSiguienteSinMisionesActivasDejaAlDonanteSinMisionEnCurso() {
        CategoriaDonante sostenedor = new CategoriaDonante("Sostenedor", null);
        Mision retirada = mision("Retirada", 2, new EstrategiaDonacionExitosa());
        retirada.setActiva(false);
        sostenedor.agregarMisiones(retirada);
        CategoriaDonante colaborador = new CategoriaDonante("Colaborador", sostenedor);
        colaborador.agregarMisiones(mision("Primera entrega", 1, new EstrategiaDonacionExitosa()));
        Donante donante = new Donante(1L, "Ana", null, colaborador);
        YearMonth periodo = YearMonth.now();

        donante.registrarDonacionEntregada(10L, 7L, periodo);
        donante.completarMisionActual(periodo);

        assertEquals("Sostenedor", donante.getCategoriaActual().getNombre());
        assertNull(donante.getProgresoMisionActual());
    }
}
