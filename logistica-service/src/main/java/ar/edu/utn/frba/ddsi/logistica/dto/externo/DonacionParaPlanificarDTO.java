package ar.edu.utn.frba.ddsi.logistica.dto.externo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DonacionParaPlanificarDTO(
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