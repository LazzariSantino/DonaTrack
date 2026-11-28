package ar.edu.utn.frba.ddsi.front.dto.incentivo;

public record AnaliticaMensualResponse(
        String anioYMes,
        int puestoEnElRanking,
        int misionesCompletadas,
        int cantidadDonaciones,
        int cantidadEntidadesAyudadas,
        int cantidadSubcategoriasDistintas,
        double cantidadBienesDonados) {
}
