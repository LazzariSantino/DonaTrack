package ar.edu.utn.frba.ddsi.front.dto.incentivo;

public record MetricaAcumuladaResponse(
        int cantidadDonacionesAcumuladas,
        int cantidadMisionesCompletadasAcumuladas,
        int cantidadEntidadesBeneficiariasAyudadasAcumuladas,
        int cantidadSubcategoriasDistintasDonadasAcumuladas,
        double cantidadBienesDonadosAcumulados) {
}
