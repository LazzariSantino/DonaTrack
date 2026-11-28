package ar.edu.utn.frba.ddsi.front.views;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

public final class MapaSerializado {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private MapaSerializado() {
    }

    public static String json(List<PuntoDelMapa> puntos) {
        try {
            return JSON.writeValueAsString(puntos);
        } catch (RuntimeException e) {
            return "[]";
        }
    }
}
