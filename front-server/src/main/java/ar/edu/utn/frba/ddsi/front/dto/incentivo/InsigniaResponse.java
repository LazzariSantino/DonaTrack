package ar.edu.utn.frba.ddsi.front.dto.incentivo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public record InsigniaResponse(Long id, String nombre, String descripcion, String imagen,
                               boolean visible, LocalDateTime obtenidaEn) {

    public boolean tieneImagen() {
        return imagen != null && !imagen.isBlank();
    }

    public String desde() {
        if (obtenidaEn == null) {
            return descripcion;
        }
        return "Desde " + obtenidaEn.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-AR")));
    }
}
