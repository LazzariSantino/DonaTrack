package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;

public abstract class EstrategiaMision {
    public abstract int registrarNuevaCargaDonacion(ProgresoMision progreso, CargaDonacion nuevaCarga);

    public abstract int registrarDonacionExitosa(ProgresoMision progreso);

    public void evaluarRachaPorPasoDelTiempo(ProgresoMision progresoMision) {
    }

    @Override
    public boolean equals(Object otra) {
        return otra != null && this.getClass().equals(otra.getClass());
    }

    @Override
    public int hashCode() {
        return this.getClass().hashCode();
    }
}
