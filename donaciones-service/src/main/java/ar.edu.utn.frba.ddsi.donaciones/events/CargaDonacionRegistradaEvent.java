package ar.edu.utn.frba.ddsi.donaciones.events;

import ar.edu.utn.frba.ddsi.donaciones.dto.incentivos.IncentivosBienDonadoDTO;

import java.time.LocalDateTime;
import java.util.List;

public record CargaDonacionRegistradaEvent(
        Long cargaId,
        Long donanteId,
        String nombreDonante,
        String contactoDonante,
        String medio,
        String descripcion,
        List<IncentivosBienDonadoDTO> bienes,
        LocalDateTime fechaDeCarga,
        List<String> detalleDeBienes,
        Integer cantidadDeDonaciones) {
}
