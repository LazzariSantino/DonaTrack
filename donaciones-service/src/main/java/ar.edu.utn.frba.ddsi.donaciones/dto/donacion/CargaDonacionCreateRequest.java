package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import java.time.LocalDateTime;
import java.util.List;

public record CargaDonacionCreateRequest(
        Long donanteId,
        String descripcion,
        List<BienDonadoCreateDTO> bienes,
        LocalDateTime fechaDeCarga
) {
}
