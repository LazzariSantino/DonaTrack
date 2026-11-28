package ar.edu.utn.frba.ddsi.incentivos.dto.metricas;

public record AnaliticaMensualResponse(
        String anioYMes,
        int puestoEnElRanking,
        int misionesCompletadas,
        int cantidadDonaciones,
        int cantidadEntidadesAyudadas,
        int cantidadSubcategoriasDistintas,
        double cantidadBienesDonados) {
}
