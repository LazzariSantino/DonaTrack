package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

public record DonacionUpdateRequest(
        Long id,
        String descripcion) {
}