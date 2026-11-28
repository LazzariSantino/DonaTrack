package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import java.time.LocalDate;

public record DetallePersonaHumana(
        String nombre,
        String apellido,
        LocalDate fechaDeNacimiento,
        String tipoDocumento,
        String documento,
        String genero,
        String calle,
        int altura,
        Integer piso,
        String departamento,
        String localidad,
        String provincia,
        String codPostal
) implements DetalleDonante {
}
