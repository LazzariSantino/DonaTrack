package ar.edu.utn.frba.ddsi.front.dto.matchmaking;

// Pesos del algoritmo semántico (entre 0 y 1, suman 1) y α del de sub-atendidos, tal como
// los guarda donaciones-service. La pantalla del admin muestra los pesos en porcentaje.
public record ParametrosDelMatchmaking(
        Double pesoTextual,
        Double pesoVolumen,
        Double pesoTipo,
        Double factorSuavizado) {

    public static ParametrosDelMatchmaking dePorcentajes(Integer textual, Integer volumen, Integer tipo,
                                                         Double factorSuavizado) {
        return new ParametrosDelMatchmaking(fraccion(textual), fraccion(volumen), fraccion(tipo), factorSuavizado);
    }

    private static Double fraccion(Integer porcentaje) {
        return porcentaje == null ? null : porcentaje / 100d;
    }

    public long porcentajeTextual() {
        return porcentaje(pesoTextual);
    }

    public long porcentajeVolumen() {
        return porcentaje(pesoVolumen);
    }

    public long porcentajeTipo() {
        return porcentaje(pesoTipo);
    }

    private static long porcentaje(Double peso) {
        return peso == null ? 0 : Math.round(peso * 100);
    }
}
