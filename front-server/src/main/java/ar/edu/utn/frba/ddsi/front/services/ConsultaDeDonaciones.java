package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.views.Filtros;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

// Qué página de donaciones se le pide a donaciones-service y con qué filtros. La página
// se cuenta desde 0, como en la API.
public record ConsultaDeDonaciones(String estado, List<String> categorias, List<String> subcategorias,
                                   Boolean asignada, List<Long> ids, String texto,
                                   int pagina, int tamanio, String orden) {

    public static final int TAMANIO = 20;
    public static final int TAMANIO_MAXIMO = 100;

    public ConsultaDeDonaciones {
        categorias = categorias == null ? List.of() : categorias;
        subcategorias = subcategorias == null ? List.of() : subcategorias;
        ids = ids == null ? List.of() : ids;
    }

    public static ConsultaDeDonaciones todas() {
        return new ConsultaDeDonaciones(null, null, null, null, null, null, 0, TAMANIO, null);
    }

    public static ConsultaDeDonaciones con(Filtros filtros) {
        return todas().conFiltros(filtros);
    }

    // Las n más nuevas.
    public static ConsultaDeDonaciones ultimas(int n) {
        return todas().enLaPagina(0, n);
    }

    public ConsultaDeDonaciones conFiltros(Filtros filtros) {
        return new ConsultaDeDonaciones(filtros.estado(), filtros.categorias(), filtros.subcategorias(),
                asignada, ids, texto, pagina, tamanio, orden);
    }

    public ConsultaDeDonaciones enEstado(String nuevoEstado) {
        return new ConsultaDeDonaciones(nuevoEstado, categorias, subcategorias, asignada, ids, texto, pagina, tamanio, orden);
    }

    public ConsultaDeDonaciones asignadas(Boolean nuevaAsignada) {
        return new ConsultaDeDonaciones(estado, categorias, subcategorias, nuevaAsignada, ids, texto, pagina, tamanio, orden);
    }

    public ConsultaDeDonaciones conIds(List<Long> nuevosIds) {
        return new ConsultaDeDonaciones(estado, categorias, subcategorias, asignada, nuevosIds, texto, pagina, tamanio, orden);
    }

    public ConsultaDeDonaciones conTexto(String nuevoTexto) {
        return new ConsultaDeDonaciones(estado, categorias, subcategorias, asignada, ids, nuevoTexto, pagina, tamanio, orden);
    }

    public ConsultaDeDonaciones enLaPagina(int nuevaPagina, int nuevoTamanio) {
        return new ConsultaDeDonaciones(estado, categorias, subcategorias, asignada, ids, texto,
                Math.max(0, nuevaPagina), Math.min(TAMANIO_MAXIMO, Math.max(1, nuevoTamanio)), orden);
    }

    public ConsultaDeDonaciones ordenadasPor(String nuevoOrden) {
        return new ConsultaDeDonaciones(estado, categorias, subcategorias, asignada, ids, texto, pagina, tamanio, nuevoOrden);
    }

    public String urlDesde(String base) {
        UriComponentsBuilder url = UriComponentsBuilder.fromUriString(base)
                .queryParam("page", pagina)
                .queryParam("size", tamanio);
        if (estado != null && !estado.isBlank()) {
            url.queryParam("estado", estado);
        }
        categorias.forEach(c -> url.queryParam("categoria", c));
        subcategorias.forEach(s -> url.queryParam("subcategoria", s));
        if (asignada != null) {
            url.queryParam("asignada", asignada);
        }
        ids.forEach(id -> url.queryParam("ids", id));
        if (texto != null && !texto.isBlank()) {
            url.queryParam("texto", texto.trim());
        }
        if (orden != null) {
            url.queryParam("sort", orden);
        }
        return url.encode().build().toUriString();
    }
}
