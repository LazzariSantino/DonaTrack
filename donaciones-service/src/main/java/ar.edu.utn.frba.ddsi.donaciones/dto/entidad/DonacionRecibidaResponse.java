package ar.edu.utn.frba.ddsi.donaciones.dto.entidad;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionResponse;

import java.time.LocalDateTime;
import java.util.List;

public record DonacionRecibidaResponse(
        Long donanteId,
        Long entidadBeneficiariaId,
        LocalDateTime momentoDeEntrega
) {
}
