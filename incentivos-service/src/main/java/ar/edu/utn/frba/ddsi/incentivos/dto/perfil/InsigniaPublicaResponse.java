package ar.edu.utn.frba.ddsi.incentivos.dto.perfil;

import java.time.LocalDateTime;

public record InsigniaPublicaResponse(String nombre, String descripcion, String imagen, LocalDateTime obtenidaEn) {
}
