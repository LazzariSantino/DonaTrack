package ar.edu.utn.frba.ddsi.incentivos.dto.perfil;

import java.time.LocalDateTime;
import java.util.List;

public record PerfilPublicoResponse(
        Long donanteId,
        String nombre,
        String categoria,
        int misionesCumplidas,
        List<InsigniaPublicaResponse> insignias,
        LocalDateTime donaDesde,
        int donaciones,
        double bienes,
        Integer mejorPuesto) {
}
