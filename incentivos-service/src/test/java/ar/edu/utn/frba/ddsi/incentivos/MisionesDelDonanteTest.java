package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.BienDonado;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Unidad;
import ar.edu.utn.frba.ddsi.incentivos.mappers.IncentivosMapper;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.DonanteInsignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.MisionCompletada;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaCompletitud;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaDonacionExitosa;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaHabilDonador;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaMision;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Reglas del Flujo 8 que viven en el dominio, sin base ni contexto de Spring.
class MisionesDelDonanteTest {

    private static Mision mision(String nombre, int objetivo, EstrategiaMision estrategia) {
        Mision mision = new Mision(nombre, nombre, objetivo, estrategia);
        mision.setInsignia(new Insignia("Insignia " + nombre, null, null));
        return mision;
    }

    private static CargaDonacion carga(LocalDateTime fecha, BienDonado... bienes) {
        CargaDonacion carga = new CargaDonacion(1L, "carga", fecha);
        carga.agregarBienes(List.of(bienes));
        return carga;
    }

    @Test
    void laMismaEntregaRecibidaDosVecesCuentaUnaSola() {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        categoria.agregarMisiones(mision("Entregas", 3, new EstrategiaDonacionExitosa()));
        Donante donante = new Donante(1L, "Ana", null, categoria);
        YearMonth marzo = YearMonth.of(2026, 3);

        assertTrue(donante.registrarDonacionEntregada(10L, 7L, marzo));
        assertFalse(donante.registrarDonacionEntregada(10L, 7L, marzo));
        assertTrue(donante.registrarDonacionEntregada(11L, 8L, marzo));

        assertEquals(2, donante.obtenerProgresoActual());
        assertEquals(2, donante.cantidadEntidadesBeneficiariasAyudadasEn(marzo));
    }

    @Test
    void laEntregaSeImputaAlMesEnQueOcurrioYNoAlDeHoy() {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        categoria.agregarMisiones(mision("Entregas", 3, new EstrategiaDonacionExitosa()));
        Donante donante = new Donante(1L, "Ana", null, categoria);

        donante.registrarDonacionEntregada(10L, 7L, YearMonth.of(2025, 1));

        assertEquals(1, donante.cantidadEntidadesBeneficiariasAyudadasEn(YearMonth.of(2025, 1)));
        assertEquals(0, donante.cantidadEntidadesBeneficiariasAyudadasEn(YearMonth.now()));
    }

    @Test
    void unaCargaQueCompletaUnaMisionSeMideContraLaSiguiente() {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        categoria.agregarMisiones(
                mision("Volumen", 20, new EstrategiaHabilDonador()),
                mision("Variedad", 2, new EstrategiaCompletitud()));
        Donante donante = new Donante(1L, "Ana", null, categoria);
        LocalDateTime marzo = LocalDateTime.of(2026, 3, 10, 12, 0);
        CargaDonacion cargaGrandeYVariada = carga(marzo,
                new BienDonado(15, Unidad.UNIDADES, 1L, 11L),
                new BienDonado(15, Unidad.UNIDADES, 2L, 21L));

        donante.registrarNuevaDonacion(cargaGrandeYVariada);
        assertTrue(donante.getProgresoMisionActual().estaCompletada());
        donante.completarMisionActual(YearMonth.from(marzo));
        donante.reevaluarCargaEnMisionActual(cargaGrandeYVariada);

        assertEquals("Variedad", donante.getProgresoMisionActual().getMision().getNombre());
        assertTrue(donante.getProgresoMisionActual().estaCompletada());
    }

    @Test
    void laMisionCompletadaCuentaEnElMesDelHecho() {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        categoria.agregarMisiones(mision("Volumen", 20, new EstrategiaHabilDonador()));
        Donante donante = new Donante(1L, "Ana", null, categoria);

        donante.completarMisionActual(YearMonth.of(2025, 6));

        assertEquals(1, donante.misionesCompletadasEnElMes(YearMonth.of(2025, 6)));
        assertEquals(0, donante.misionesCompletadasEnElMes(YearMonth.now()));
    }

    @Test
    void ganarUnaInsigniaQueYaTieneConservaLaOriginal() {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        Mision primera = mision("Volumen", 20, new EstrategiaHabilDonador());
        Mision segunda = mision("Variedad", 2, new EstrategiaCompletitud());
        categoria.agregarMisiones(primera, segunda);
        Donante donante = new Donante(1L, "Ana", null, categoria);
        Insignia constancia = primera.getInsignia();

        donante.completarMisionActual(YearMonth.of(2026, 3));
        DonanteInsignia original = donante.getInsignias().getFirst();
        donante.cambiarVisibilidadDeInsignia(constancia, false);
        segunda.setInsignia(constancia);
        donante.completarMisionActual(YearMonth.of(2026, 4));

        assertEquals(1, donante.getInsignias().size());
        assertSame(original, donante.getInsignias().getFirst());
        assertFalse(donante.getInsignias().getFirst().isVisible());
        assertSame(constancia, donante.getMisionesCompletadas().getLast().getInsignia());
    }

    @Test
    void elHistorialMuestraLaInsigniaGanadaAunqueDespuesSeMuevaDeMision() {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", null);
        Mision volumen = mision("Volumen", 20, new EstrategiaHabilDonador());
        categoria.agregarMisiones(volumen);
        Donante donante = new Donante(1L, "Ana", null, categoria);

        MisionCompletada completada = donante.completarMisionActual(YearMonth.of(2026, 3));
        volumen.setInsignia(new Insignia("Otra", null, "/subidas/insignias/otra.png"));

        assertEquals("Insignia Volumen", new IncentivosMapper().toResponse(completada).insignia().nombre());
    }
}
