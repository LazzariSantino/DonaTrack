package ar.edu.utn.frba.ddsi.incentivos.dto.metricas;

import java.time.YearMonth;

public record MetricaResponse(
        YearMonth anioYMes,
        int posicionEnElRankingDelMes,
        int mejorPuestoAlcanzado,
        int cantidadDonacionesEnElMes,
        int cantidadMisionesCompletadasEnElMes,
        int cantidadEntidadesBeneficiariasAyudadasEnElMes,
        int cantidadSubcategoriasDistintasDonadas,
        double cantidadBienesDonadosEnElMes,
        MetricaAcumuladaResponse metricasAcumuladas,
        // Período del ranking del que sale el puesto; null si todavía no se publicó ninguno.
        String periodoDelRanking
) {
}
