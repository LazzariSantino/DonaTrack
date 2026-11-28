package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import java.time.LocalDateTime;
import java.util.List;

// Las cargas vistas desde adentro del donante: no repiten a quién pertenecen.
public record CargaDonacionResumenResponse(
        Long cargaId,
        String descripcion,
        LocalDateTime fechaDeCarga,
        List<BienDonadoResponse> bienesDonados) {
}
