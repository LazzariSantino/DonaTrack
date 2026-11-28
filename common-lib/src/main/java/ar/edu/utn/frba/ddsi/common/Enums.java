package ar.edu.utn.frba.ddsi.common;

import java.util.Arrays;
import java.util.stream.Collectors;

// Enum.valueOf lanza un mensaje con el nombre completo de la clase, que no le sirve a
// quien consume la API y expone la estructura interna del proyecto.
public final class Enums {

    private Enums() {
    }

    public static <E extends Enum<E>> E valorDe(Class<E> tipo, String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El campo '" + campo + "' es obligatorio");
        }

        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "'" + valor + "' no es un valor válido para " + campo + ". Opciones: "
                            + Arrays.stream(tipo.getEnumConstants())
                            .map(Enum::name)
                            .collect(Collectors.joining(", ")));
        }
    }
}
