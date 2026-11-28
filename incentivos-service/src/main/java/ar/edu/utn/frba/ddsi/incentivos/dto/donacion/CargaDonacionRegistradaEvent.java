package ar.edu.utn.frba.ddsi.incentivos.dto.donacion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CargaDonacionRegistradaEvent(
        Long cargaId,
        Long donanteId,
        String nombreDonante,
        String contactoDonante,
        String medio,
        String descripcion,
        List<IncentivosBienDonadoDTO> bienes,
        LocalDateTime fechaDeCarga
) {
}
