package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import java.time.LocalDateTime;

// Lo mínimo para que otro servicio abra una ficha: el resto de sus datos no sale de acá.
public record DonanteSyncResponse(
        Long idExterno,
        String nombre,
        LocalDateTime fechaDeAlta) {
}
