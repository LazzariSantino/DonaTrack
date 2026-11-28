package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;

import java.time.LocalDate;

public record BienDonadoCreateDTO(
        String descripcion,
        Long subcategoriaId,
        Double cantidad,
        String unidad,
        String estadoFisico,
        String fechaVencimiento,
        String foto
) {}
