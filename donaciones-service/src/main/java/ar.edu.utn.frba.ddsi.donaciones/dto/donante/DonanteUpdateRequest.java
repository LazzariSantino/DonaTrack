package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

public record DonanteUpdateRequest(
        Long id,
        Long tipoDonanteId,
        String medioDeContacto,
        DetalleDonante detalle
) {
}
