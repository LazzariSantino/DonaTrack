package ar.edu.utn.frba.ddsi.logistica.dto.camion;

public record CamionCreateRequest(
        String patente,
        String marca,
        String modelo,
        Double capacidadVolumen,
        Double altura,
        Double capacidadDeCarga
) {
}