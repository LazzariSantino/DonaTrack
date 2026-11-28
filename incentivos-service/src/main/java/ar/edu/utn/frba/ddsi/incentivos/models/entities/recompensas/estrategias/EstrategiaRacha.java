package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;

import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

public class EstrategiaRacha extends EstrategiaMision {

    @Override
    public int registrarNuevaCargaDonacion(ProgresoMision progreso, CargaDonacion nuevaCarga) {

        if (progreso.getProgresoActual() == 0 || progreso.getFechaUltimaActualizacion() == null) {
            return 1;
        }

        YearMonth mesDonacion = YearMonth.from(nuevaCarga.getFechaDeCarga());
        YearMonth mesUltima = YearMonth.from(progreso.getFechaUltimaActualizacion());
        long mesesDiferencia = ChronoUnit.MONTHS.between(mesUltima, mesDonacion);

        if (mesesDiferencia == 0) {
            return 0;

        } else if (mesesDiferencia == 1) {
            return 1;

        } else {
            return 1 - progreso.getProgresoActual();
        }
    }

    @Override
    public int registrarDonacionExitosa(ProgresoMision progreso) {
        return 0;
    }

    @Override
    public void evaluarRachaPorPasoDelTiempo(ProgresoMision progreso) {
        if (progreso.getProgresoActual() == 0 || progreso.estaCompletada()) {
            return;
        }

        YearMonth mesActual = YearMonth.now();
        YearMonth mesUltima = YearMonth.from(progreso.getFechaUltimaActualizacion());
        long mesesDiferencia = ChronoUnit.MONTHS.between(mesUltima, mesActual);

        if (mesesDiferencia >= 2) {
            progreso.reiniciarProgreso();
        }
    }
}
