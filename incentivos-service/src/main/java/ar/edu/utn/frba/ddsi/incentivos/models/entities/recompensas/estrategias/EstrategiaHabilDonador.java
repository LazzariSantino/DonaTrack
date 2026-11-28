package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;

public class EstrategiaHabilDonador extends EstrategiaMision {

    // Una sola donación que supere el objetivo completa la misión: acá el objetivo es
    // el umbral de bienes de una carga, no una cantidad de cargas a acumular.
    @Override
    public int registrarNuevaCargaDonacion(ProgresoMision progreso, CargaDonacion nuevaCarga) {
        int objetivo = progreso.getMision().getObjetivo();

        return nuevaCarga.cantidadDeBienes() > objetivo ? objetivo : 0;
    }

    @Override
    public int registrarDonacionExitosa(ProgresoMision progreso) {
        return 0;
    }
}
