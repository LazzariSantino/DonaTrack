package ar.edu.utn.frba.ddsi.common.mensajeria;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class ManejadoresDeEventos {

    private final Map<String, ManejadorDeEvento<?>> porCola = new LinkedHashMap<>();

    public <E> ManejadoresDeEventos enTransaccion(ColaDeEventos cola, Class<E> tipo, Consumer<E> accion) {
        porCola.put(cola.nombre(), new ManejadorDeEvento<>(tipo, accion, true));
        return this;
    }

    public <E> ManejadoresDeEventos sinTransaccion(ColaDeEventos cola, Class<E> tipo, Consumer<E> accion) {
        porCola.put(cola.nombre(), new ManejadorDeEvento<>(tipo, accion, false));
        return this;
    }

    public ManejadorDeEvento<?> para(String cola) {
        return porCola.get(cola);
    }

    public String[] colas() {
        return porCola.keySet().toArray(String[]::new);
    }
}
