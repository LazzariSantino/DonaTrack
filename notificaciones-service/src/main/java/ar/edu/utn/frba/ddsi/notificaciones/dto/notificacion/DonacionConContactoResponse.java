package ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion;

import java.time.LocalDate;
import java.util.List;

public record DonacionConContactoResponse(
        Long donanteId,
        String medioDeContacto,
        String destinatario,
        LocalDate fechaDonacion,
        List<BienDonadoDetalle> bienes
) {}