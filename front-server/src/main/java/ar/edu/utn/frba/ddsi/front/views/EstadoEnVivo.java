package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.logistica.UbicacionResponse;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Lo que el navegador vuelve a pedir cada pocos segundos en las páginas de seguimiento
// (ver js/mapa.js): los puntos del mapa, los textos que cambian con cada reporte del GPS
// (identificados por data-vivo en la plantilla) y una huella de lo que hay en pantalla.
// Si la huella cambia (llegó una entrega, salió otra, avanzó la ruta) la página se recarga
// entera; si no, sólo se mueven los marcadores y se reemplazan los textos.
public record EstadoEnVivo(List<PuntoDelMapa> puntos, Map<String, String> textos, Map<String, String> clases,
                           String huella) {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static Constructor nuevo() {
        return new Constructor();
    }

    public static String horaDeAhora() {
        return HORA.format(LocalTime.now());
    }

    public static final class Constructor {
        private final List<PuntoDelMapa> puntos = new ArrayList<>();
        private final Map<String, String> textos = new LinkedHashMap<>();
        private final Map<String, String> clases = new LinkedHashMap<>();
        private final List<String> huella = new ArrayList<>();

        private Constructor() {
            this.textos.put("actualizado", horaDeAhora());
        }

        public Constructor puntos(List<PuntoDelMapa> puntos) {
            this.puntos.addAll(puntos);
            return this;
        }

        public Constructor texto(String clave, String valor) {
            this.textos.put(clave, valor);
            return this;
        }

        // Los textos de un camión que cambian con cada posición: cuándo reportó y si se mueve.
        public Constructor camion(String clave, UbicacionResponse ubicacion) {
            this.textos.put("reporte-" + clave, UbicacionResponse.reporteDe(ubicacion));
            this.textos.put("hora-" + clave, UbicacionResponse.horaDe(ubicacion));
            this.textos.put("marcha-" + clave, UbicacionResponse.marchaDe(ubicacion));
            this.clases.put("marcha-" + clave, UbicacionResponse.claseDeLaMarchaDe(ubicacion));
            return this;
        }

        public Constructor huella(Object parte) {
            this.huella.add(String.valueOf(parte));
            return this;
        }

        public EstadoEnVivo listo() {
            return new EstadoEnVivo(List.copyOf(puntos), Map.copyOf(textos), Map.copyOf(clases),
                    String.join("|", huella));
        }
    }
}
