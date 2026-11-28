package ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking;

// Los pesos del algoritmo semántico (deben sumar 1) y el factor de suavizado α del de sub-atendidos.
public record ParametrosMatchmaking(
        Double pesoTextual,
        Double pesoVolumen,
        Double pesoTipo,
        Double factorSuavizado) {
}
