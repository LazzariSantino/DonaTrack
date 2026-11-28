package ar.edu.utn.frba.ddsi.logistica.dto.chofer;

public record ChoferResponse(
        Long legajo,
        String nombre,
        String apellido,
        String camionId,
        String patente
) {
}
