package ar.edu.utn.frba.ddsi.logistica.dto.camion;

public record CamionResponse(
        String id,
        String patente,
        String marca,
        String modelo,
        Double capacidadVolumen,
        Double altura,
        Double capacidadDeCarga,
        String rutaActualId,
        UbicacionDTO ubicacionActual
) {
}