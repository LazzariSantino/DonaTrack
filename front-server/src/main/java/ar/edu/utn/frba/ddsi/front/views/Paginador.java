package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponents;

import java.util.ArrayList;
import java.util.List;

// Los enlaces del paginador de una vista. En la URL la página se cuenta desde 1
// (?pagina=1); conserva el resto de los parámetros, así no se pierden los filtros.
public record Paginador(int actual, int paginas, long total, long desde, long hasta,
                        String anterior, String siguiente, List<Enlace> enlaces) {

    public static final String PARAMETRO = "pagina";
    private static final int VECINAS = 2;

    public record Enlace(int numero, String url, boolean esActual, boolean esSalto) {
    }

    public static Paginador de(Pagina<?> pagina) {
        return de(pagina, PARAMETRO, null);
    }

    // Para una página con dos listados: cada uno pasa de página con su propio parámetro y vuelve a su ancla.
    public static Paginador de(Pagina<?> pagina, String parametro, String ancla) {
        int actual = pagina.pagina() + 1;
        int paginas = Math.max(1, pagina.totalPaginas());
        List<Enlace> enlaces = new ArrayList<>();
        int anteriorAgregado = 0;
        for (int n = 1; n <= paginas; n++) {
            boolean seMuestra = n == 1 || n == paginas || Math.abs(n - actual) <= VECINAS;
            if (!seMuestra) {
                continue;
            }
            if (anteriorAgregado != 0 && n - anteriorAgregado > 1) {
                enlaces.add(new Enlace(0, null, false, true));
            }
            enlaces.add(new Enlace(n, urlDe(n, parametro, ancla), n == actual, false));
            anteriorAgregado = n;
        }
        long desde = pagina.totalElementos() == 0 ? 0 : (long) pagina.pagina() * pagina.tamanio() + 1;
        long hasta = desde == 0 ? 0 : desde + pagina.contenido().size() - 1;
        return new Paginador(actual, paginas, pagina.totalElementos(), desde, hasta,
                actual > 1 ? urlDe(actual - 1, parametro, ancla) : null,
                actual < paginas ? urlDe(actual + 1, parametro, ancla) : null,
                enlaces);
    }

    // La página pedida en la URL (desde 1) pasada a la de la API (desde 0).
    public static int indiceDe(int paginaDeLaUrl) {
        return Math.max(1, paginaDeLaUrl) - 1;
    }

    public boolean hayVarias() {
        return paginas > 1;
    }

    private static String urlDe(int numero, String parametro, String ancla) {
        UriComponents url = ServletUriComponentsBuilder.fromCurrentRequest()
                .replaceQueryParam("perfil")
                .replaceQueryParam(parametro, numero)
                .build();
        return url.getPath() + "?" + url.getQuery() + (ancla == null ? "" : "#" + ancla);
    }
}
