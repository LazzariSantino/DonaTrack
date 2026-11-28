package ar.edu.utn.frba.ddsi.front.dto.logistica;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public record CamionResponse(
        String id,
        String patente,
        String marca,
        String modelo,
        Double capacidadVolumen,
        Double altura,
        Double capacidadDeCarga,
        String rutaActualId,
        UbicacionResponse ubicacionActual) {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter DIA_Y_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    public String marcaYModelo() {
        if ((marca == null || marca.isBlank()) && (modelo == null || modelo.isBlank())) {
            return "Sin marca ni modelo";
        }
        return ((marca == null ? "" : marca + " ") + (modelo == null ? "" : modelo)).trim();
    }

    public boolean estaEnRuta() {
        return rutaActualId != null && !rutaActualId.isBlank();
    }

    public String estadoLegible() {
        return this.estaEnRuta() ? "En ruta" : "En depósito";
    }

    public String claseDelChip() {
        return this.estaEnRuta() ? "p-info" : "p-ok";
    }

    public String estadoParaFiltrar() {
        return this.estaEnRuta() ? "ruta" : "disponible";
    }

    public String volumen() {
        return formato(capacidadVolumen, 0, 1);
    }

    public String carga() {
        return formato(capacidadDeCarga, 0, 0);
    }

    public String alturaEnMetros() {
        return formato(altura, 2, 2);
    }

    public String ubicacionEnPalabras() {
        if (ubicacionActual == null || ubicacionActual.timestamp() == null) {
            return "Sin posición informada";
        }
        return "Última posición: " + DIA_Y_HORA.format(ubicacionActual.timestamp());
    }

    public String marcha() {
        return UbicacionResponse.marchaDe(ubicacionActual);
    }

    public String claseDeLaMarcha() {
        return UbicacionResponse.claseDeLaMarchaDe(ubicacionActual);
    }

    public String ultimoReporte() {
        return UbicacionResponse.reporteDe(ubicacionActual);
    }

    private static String formato(Double valor, int minimoDecimales, int maximoDecimales) {
        if (valor == null) {
            return "—";
        }
        NumberFormat formato = NumberFormat.getNumberInstance(ES_AR);
        formato.setMinimumFractionDigits(minimoDecimales);
        formato.setMaximumFractionDigits(maximoDecimales);
        return formato.format(valor);
    }
}
