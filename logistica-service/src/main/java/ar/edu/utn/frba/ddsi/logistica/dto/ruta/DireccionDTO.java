package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

public record DireccionDTO(
        String calle,
        int altura,
        Integer piso,
        String departamento,
        String localidad,
        String provincia,
        String codPostal,
        Double latitud,
        Double longitud
) {
}