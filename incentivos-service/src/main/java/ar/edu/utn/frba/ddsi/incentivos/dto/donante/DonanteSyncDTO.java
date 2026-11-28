package ar.edu.utn.frba.ddsi.incentivos.dto.donante;

import java.time.LocalDateTime;

public record DonanteSyncDTO(
        Long idExterno,
        String nombre,
        LocalDateTime fechaDeAlta
) {
}
