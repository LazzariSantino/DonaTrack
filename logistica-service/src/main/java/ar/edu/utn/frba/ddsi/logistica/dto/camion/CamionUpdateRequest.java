package ar.edu.utn.frba.ddsi.logistica.dto.camion;

public record CamionUpdateRequest(
        String id,
        String patente,
        String marca,
        String modelo,
        Double capacidadVolumen,
        Double altura,
        Double capacidadDeCarga
) {
}