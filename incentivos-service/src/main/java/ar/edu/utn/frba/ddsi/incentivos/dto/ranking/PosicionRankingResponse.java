package ar.edu.utn.frba.ddsi.incentivos.dto.ranking;

import java.util.List;

public record PosicionRankingResponse(
        int puesto,
        Long donanteId,
        String nombreDonante,
        String categoriaDonante,
        int misionesCompletadas,
        int donaciones,
        double bienesAportados,
        List<String> insignias) {
}
