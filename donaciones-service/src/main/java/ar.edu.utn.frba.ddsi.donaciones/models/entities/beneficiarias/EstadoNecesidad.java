package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

// No se guarda: sale de lo recibido en el período vigente. Una extraordinaria SATISFECHA
// lo queda para siempre; una recurrente vuelve a ABIERTA cuando arranca el período siguiente.
public enum EstadoNecesidad {
    ABIERTA,
    PARCIALMENTE_CUBIERTA,
    SATISFECHA
}
