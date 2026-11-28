package ar.edu.utn.frba.ddsi.front.dto.donante;

// Resultado del control de inactividad que se dispara a mano: a cuántos donantes se les avisó.
public record AvisoDeInactividadResponse(int avisados) {

    public String mensaje() {
        return switch (avisados) {
            case 0 -> "No hay donantes inactivos a los que todavía no se les haya avisado.";
            case 1 -> "Se le avisó a 1 donante que lleva más de 20 días sin donar.";
            default -> "Se les avisó a " + avisados + " donantes que llevan más de 20 días sin donar.";
        };
    }
}
