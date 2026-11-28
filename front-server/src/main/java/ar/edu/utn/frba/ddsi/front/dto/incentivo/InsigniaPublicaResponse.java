package ar.edu.utn.frba.ddsi.front.dto.incentivo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public record InsigniaPublicaResponse(String nombre, String descripcion, String imagen, LocalDateTime obtenidaEn) {

    public boolean tieneImagen() {
        return imagen != null && !imagen.isBlank();
    }

    public String desde() {
        return obtenidaEn == null ? null
                : "Desde " + obtenidaEn.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-AR")));
    }
}
