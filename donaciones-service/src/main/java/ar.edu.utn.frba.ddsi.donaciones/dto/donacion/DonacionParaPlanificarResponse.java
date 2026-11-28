package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

public record DonacionParaPlanificarResponse(
        Long donacionId,
        Long entidadBeneficiariaId,
        String calle,
        int altura,
        Integer piso,
        String departamento,
        String localidad,
        String provincia,
        String codPostal,
        Double latitud,
        Double longitud,
        double pesoKgEstimado,
        double volumenM3Estimado
) {
}