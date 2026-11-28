package ar.edu.utn.frba.ddsi.front.dto.incentivo;

public record MetricaResponse(
        String anioYMes,
        int posicionEnElRankingDelMes,
        int mejorPuestoAlcanzado,
        int cantidadDonacionesEnElMes,
        int cantidadMisionesCompletadasEnElMes,
        int cantidadEntidadesBeneficiariasAyudadasEnElMes,
        int cantidadSubcategoriasDistintasDonadas,
        double cantidadBienesDonadosEnElMes,
        MetricaAcumuladaResponse metricasAcumuladas,
        String periodoDelRanking) {

    // "octubre 2026": el mes del ranking del que sale el puesto, que no tiene por qué ser el actual.
    public String mesDelRanking() {
        return periodoDelRanking == null ? null : RankingMensualResponse.mesYAnioDe(periodoDelRanking).toLowerCase();
    }
}
