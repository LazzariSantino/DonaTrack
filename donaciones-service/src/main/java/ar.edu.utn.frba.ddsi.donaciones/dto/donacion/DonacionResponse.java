package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Lo que necesita una pantalla para mostrar una donación sin tener que pedir nada más
public record DonacionResponse(
        Long donacionId,
        Long donanteId,
        String donante,
        Long subcategoriaId,
        String subcategoria,
        String categoria,
        String descripcion,
        List<BienDonadoResponse> bienes,
        LocalDate fechaDeVencimiento,
        String estadoFisico,
        String estadoDonacion,
        LocalDateTime fechaDeAlta,
        LocalDateTime fechaUltimoEstado,
        Long entidadBeneficiariaId,
        String entidadBeneficiaria) {
}
