package ar.edu.utn.frba.ddsi.front.dto.graphql;

import java.util.List;
import java.util.Map;

// Lo que devuelve un servicio GraphQL: siempre un 200, con los datos pedidos y, si algo
// falló, la lista de errores (cada uno con su clasificación en extensions).
public record RespuestaGraphQl<T>(Map<String, T> data, List<ErrorGraphQl> errors) {

    public record ErrorGraphQl(String message, Map<String, Object> extensions) {

        public String clasificacion() {
            return extensions == null ? null : String.valueOf(extensions.get("classification"));
        }
    }

    public boolean tieneErrores() {
        return errors != null && !errors.isEmpty();
    }
}
