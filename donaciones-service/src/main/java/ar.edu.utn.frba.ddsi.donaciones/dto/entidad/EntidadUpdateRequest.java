package ar.edu.utn.frba.ddsi.donaciones.dto.entidad;

import java.util.List;

public record EntidadUpdateRequest(
        Long id,
        String tipo,
        String razonSocial,
        String calle,
        int altura,
        Integer piso,
        String departamento,
        String localidad,
        String provincia,
        String codPostal,
        String medioDeContacto,
        List<String> correosPersonasRepresentantes,
        Double latitud,
        Double longitud,
        // EMAIL, SMS o WHATSAPP. Si no viene, se deduce del valor (compatibilidad con los clientes viejos).
        String tipoMedioDeContacto) {
}
