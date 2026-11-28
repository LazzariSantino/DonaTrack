package ar.edu.utn.frba.ddsi.front.dto.matchmaking;

public record NecesidadRankingResponse(
        Long idNecesidad,
        Long idEntidadBeneficiaria,
        String razonSocialEntidad,
        String subcategoria,
        String tipoNecesidad,
        double score) {

    public int puntaje() {
        return (int) Math.round(score * 100);
    }
}
