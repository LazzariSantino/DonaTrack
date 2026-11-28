package ar.edu.utn.frba.ddsi.front.dto.entidad;

import java.util.Map;

public record ResumenDeEntidades(long total, Map<String, Long> porTipo) {

    public static final ResumenDeEntidades VACIO = new ResumenDeEntidades(0, Map.of());

    public long de(String tipo) {
        return porTipo == null ? 0 : porTipo.getOrDefault(tipo, 0L);
    }
}
