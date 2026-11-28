package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;

public class EstrategiaDonacionExitosa extends EstrategiaMision {
    @Override
    public int registrarDonacionExitosa(ProgresoMision progreso) {
        return 1;
    }

    @Override
    public int registrarNuevaCargaDonacion(ProgresoMision progreso, CargaDonacion nuevaCarga) {
        return 0;
    }
}
