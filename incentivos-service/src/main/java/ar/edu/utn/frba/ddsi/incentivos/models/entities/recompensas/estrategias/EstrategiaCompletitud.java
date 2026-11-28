package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;

public class EstrategiaCompletitud extends EstrategiaMision {

    // Una sola donación que cubra el objetivo completa la misión: acá el objetivo es
    // la cantidad de categorías distintas dentro de una carga.
    @Override
    public int registrarNuevaCargaDonacion(ProgresoMision progreso, CargaDonacion nuevaCarga) {
        int objetivo = progreso.getMision().getObjetivo();

        return nuevaCarga.cantidadCategoriasDonadas() >= objetivo ? objetivo : 0;
    }

    @Override
    public int registrarDonacionExitosa(ProgresoMision progreso) {
        return 0;
    }
}
