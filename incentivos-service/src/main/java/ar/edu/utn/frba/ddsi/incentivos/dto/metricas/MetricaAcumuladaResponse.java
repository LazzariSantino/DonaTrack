package ar.edu.utn.frba.ddsi.incentivos.dto.metricas;

public record MetricaAcumuladaResponse(
        int cantidadDonacionesAcumuladas,
        int cantidadMisionesCompletadasAcumuladas,
        int cantidadEntidadesBeneficiariasAyudadasAcumuladas,
        int cantidadSubcategoriasDistintasDonadasAcumuladas,
        double cantidadBienesDonadosAcumulados
) {
}
