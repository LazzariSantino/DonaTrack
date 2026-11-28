package ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking;

// Trae la entidad y el tipo para que quien muestra el ranking no tenga que pedir aparte
// todas las necesidades.
public record NecesidadRankingResponse(
        Long idNecesidad,
        Long idEntidadBeneficiaria,
        String razonSocialEntidad,
        String subcategoria,
        String tipoNecesidad,
        double score) {
}
