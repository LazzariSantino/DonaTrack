package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

public class TipoExtraordinaria implements TipoNecesidad {

    @Override
    public double urgencia() {
        return 1d;
    }

    @Override
    public String getTipoNombre() {
        return "EXTRAORDINARIA";
    }
}
