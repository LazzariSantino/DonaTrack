package ar.edu.utn.frba.ddsi.front.views;

import java.io.Serializable;
import java.text.NumberFormat;
import java.util.Locale;

public record CsvPendiente(String nombre, byte[] contenido) implements Serializable {

    public String tamanio() {
        NumberFormat formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-AR"));
        formato.setMaximumFractionDigits(1);
        double kb = contenido.length / 1024.0;
        return kb < 1024 ? formato.format(Math.max(1, Math.round(kb))) + " KB" : formato.format(kb / 1024) + " MB";
    }
}
