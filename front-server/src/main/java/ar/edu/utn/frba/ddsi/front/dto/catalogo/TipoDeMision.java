package ar.edu.utn.frba.ddsi.front.dto.catalogo;

import java.util.Arrays;

public enum TipoDeMision {
    HABIL_DONADOR("Hábil donador", "bienes en una sola donación"),
    RACHA("Racha", "meses seguidos donando"),
    COMPLETITUD("Completitud", "categorías de bienes distintas"),
    DONACION_EXITOSA("Donaciones exitosas", "donaciones recibidas por entidades");

    private final String nombre;
    private final String unidad;

    TipoDeMision(String nombre, String unidad) {
        this.nombre = nombre;
        this.unidad = unidad;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUnidad() {
        return unidad;
    }

    public static TipoDeMision de(String codigo) {
        return Arrays.stream(values()).filter(tipo -> tipo.name().equals(codigo)).findFirst().orElse(null);
    }
}
