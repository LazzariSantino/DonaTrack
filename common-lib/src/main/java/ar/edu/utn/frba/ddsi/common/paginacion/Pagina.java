package ar.edu.utn.frba.ddsi.common.paginacion;

import java.util.List;
import java.util.function.Function;

// Formato único de las respuestas paginadas de todos los servicios. Lo comparten los
// servicios, que lo arman, y el front, que lo lee. La página se cuenta desde 0, como en
// el parámetro ?page= de la API.
public record Pagina<T>(List<T> contenido, int pagina, int tamanio, long totalElementos,
                        int totalPaginas, boolean primera, boolean ultima) {

    public Pagina {
        contenido = contenido == null ? List.of() : List.copyOf(contenido);
    }

    public static <T> Pagina<T> de(List<T> contenido, int pagina, int tamanio, long totalElementos) {
        int totalPaginas = tamanio <= 0 ? 1 : (int) Math.max(1, (totalElementos + tamanio - 1) / tamanio);
        return new Pagina<>(contenido, pagina, tamanio, totalElementos, totalPaginas,
                pagina <= 0, pagina >= totalPaginas - 1);
    }

    public static <T> Pagina<T> vacia(int tamanio) {
        return de(List.of(), 0, tamanio, 0);
    }

    public <R> Pagina<R> map(Function<? super T, ? extends R> transformacion) {
        return new Pagina<>(contenido.stream().<R>map(transformacion).toList(), pagina, tamanio,
                totalElementos, totalPaginas, primera, ultima);
    }

    public boolean estaVacia() {
        return contenido.isEmpty();
    }
}
