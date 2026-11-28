package ar.edu.utn.frba.ddsi.front.views;

import java.util.List;
import java.util.Map;

// Lo que se eligió en los filtros de un listado de donaciones. El filtrado lo resuelve
// donaciones-service; acá sólo se arman los enlaces de los chips.
public record Filtros(String estado, List<String> categorias, List<String> subcategorias) {

    public static final List<String> ESTADOS = List.of(
            "EN_DEPOSITO", "ASIGNACION_REALIZADA", "LISTA_PARA_ENTREGAR", "EN_TRASLADO",
            "ENTREGADA", "ENTREGA_FALLIDA", "VENCIDA");

    public Filtros(String estado, List<String> categorias, List<String> subcategorias) {
        this.estado = estado == null || estado.isBlank() ? null : estado;
        this.categorias = categorias == null ? List.of() : categorias;
        this.subcategorias = subcategorias == null ? List.of() : subcategorias;
    }

    public static final Map<String, String> ETIQUETAS = Map.of(
            "EN_DEPOSITO", "En depósito",
            "ASIGNACION_REALIZADA", "Asignación realizada",
            "LISTA_PARA_ENTREGAR", "Lista para entregar",
            "EN_TRASLADO", "En traslado",
            "ENTREGADA", "Entregada",
            "ENTREGA_FALLIDA", "Entrega fallida",
            "VENCIDA", "Vencida");

    public static String etiquetaDe(String estado) {
        return estado == null || estado.isBlank() ? "Todos los estados" : ETIQUETAS.getOrDefault(estado, estado);
    }

    public List<String> alternarCategoria(String nombre) {
        List<String> nuevas = new java.util.ArrayList<>(categorias);
        if (!nuevas.remove(nombre)) {
            nuevas.add(nombre);
        }
        return nuevas;
    }

    public List<String> alternarSubcategoria(String nombre) {
        List<String> nuevas = new java.util.ArrayList<>(subcategorias);
        if (!nuevas.remove(nombre)) {
            nuevas.add(nombre);
        }
        return nuevas;
    }

    public List<String> subcategoriasSin(String categoria, List<String> subcategoriasDeEsaCategoria) {
        return subcategorias.stream().filter(s -> !subcategoriasDeEsaCategoria.contains(s)).toList();
    }

    public boolean hayAlguno() {
        return estado != null || !categorias.isEmpty() || !subcategorias.isEmpty();
    }

    public boolean tieneCategorias() {
        return !categorias.isEmpty();
    }

    public boolean esElEstado(String otro) {
        return estado == null ? otro == null || otro.isBlank() : estado.equals(otro);
    }

    public boolean tieneCategoria(String nombre) {
        return categorias.contains(nombre);
    }

    public boolean tieneSubcategoria(String nombre) {
        return subcategorias.contains(nombre);
    }
}
