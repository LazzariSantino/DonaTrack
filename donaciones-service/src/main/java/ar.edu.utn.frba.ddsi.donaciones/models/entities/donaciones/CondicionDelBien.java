package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import java.time.LocalDate;

// Qué datos tiene sentido pedirle a un bien, y si puede vencerse. Un alimento vence pero no
// se dona "usado"; una silla se dona usada o nueva pero no vence. El dato que no
// corresponde queda en null porque para esa condición no existe, no porque falte cargarlo.
// Como TipoNecesidad, se persiste con un AttributeConverter y las implementaciones no
// llevan anotaciones.
public interface CondicionDelBien {

    LocalDate vencimientoDe(String valorCargado);

    EstadoBien estadoFisicoDe(String valorCargado);

    boolean vencidoAl(LocalDate fechaVencimiento, LocalDate limite);

    String getCondicionNombre();
}
