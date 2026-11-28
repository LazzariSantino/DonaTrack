package ar.edu.utn.frba.ddsi.front.dto.incentivo;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public record PosicionRankingResponse(
        int puesto,
        Long donanteId,
        String nombreDonante,
        String categoriaDonante,
        int misionesCompletadas,
        int donaciones,
        double bienesAportados,
        List<String> insignias) {

    public String claseDelPuesto() {
        return puesto <= 3 ? "p" + puesto : "";
    }

    public String iniciales() {
        String[] partes = nombreDonante == null ? new String[]{"?"} : nombreDonante.trim().split("\\s+");
        if (partes.length >= 2) {
            return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
        }
        return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
    }

    public String bienesEnPalabras() {
        long bienes = Math.round(bienesAportados);
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-AR")).format(bienes)
                + (bienes == 1 ? " bien" : " bienes");
    }
}
