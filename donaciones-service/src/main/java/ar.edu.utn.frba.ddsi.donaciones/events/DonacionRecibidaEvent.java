package ar.edu.utn.frba.ddsi.donaciones.events;

import java.time.LocalDateTime;

public record DonacionRecibidaEvent(
        Long donacionId,
        Long donanteId,
        String nombreDonante,
        String contactoDonante,
        String medio,
        Long entidadBeneficiariaId,
        LocalDateTime momentoDeEntrega) {
}
