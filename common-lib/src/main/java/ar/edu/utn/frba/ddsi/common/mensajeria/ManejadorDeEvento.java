package ar.edu.utn.frba.ddsi.common.mensajeria;

import java.util.function.Consumer;

public record ManejadorDeEvento<E>(Class<E> tipo, Consumer<E> accion, boolean transaccional) {

    public void ejecutar(Object evento) {
        accion.accept(tipo.cast(evento));
    }
}
