package ar.edu.utn.frba.ddsi.front.dto.donacion;

import ar.edu.utn.frba.ddsi.front.views.Filtros;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record HistorialEstadoResponse(String estado, LocalDateTime fecha, String motivo,
                                      String responsable, String rolDelResponsable) {

    public String estadoLegible() {
        return Filtros.etiquetaDe(estado);
    }

    public String fechaLegible() {
        return fecha == null ? "—" : fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public String quienLoHizo() {
        if (rolDelResponsable == null) {
            return null;
        }
        return switch (rolDelResponsable) {
            case "ADMIN" -> "Administración";
            case "ENTIDAD" -> "Entidad beneficiaria";
            case "CHOFER" -> "Chofer";
            case "DONANTE" -> "Donante";
            default -> "Automático";
        };
    }

    public boolean tieneMotivo() {
        return motivo != null && !motivo.isBlank();
    }
}
