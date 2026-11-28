package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ChipDeBandeja(String tipo, String etiqueta, long cuantas) {

    // Un chip por tipo, a partir de cuántas notificaciones hay de cada motivo.
    public static List<ChipDeBandeja> de(Map<String, Long> porMotivo, String tipoPersona) {
        Map<String, ChipDeBandeja> chips = new LinkedHashMap<>();
        porMotivo.forEach((motivo, cuantas) -> {
            String tipo = NotificacionResponse.tipoDe(motivo);
            chips.merge(tipo,
                    new ChipDeBandeja(tipo, NotificacionResponse.etiquetaDe(motivo, tipoPersona), cuantas),
                    (viejo, nuevo) -> new ChipDeBandeja(viejo.tipo(), viejo.etiqueta(), viejo.cuantas() + nuevo.cuantas()));
        });
        return new ArrayList<>(chips.values());
    }
}
