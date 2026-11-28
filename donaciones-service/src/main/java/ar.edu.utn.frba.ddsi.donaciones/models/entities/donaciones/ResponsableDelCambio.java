package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

public record ResponsableDelCambio(String usuario, String rol) {

    public static final String ROL_SISTEMA = "SISTEMA";
    public static final ResponsableDelCambio SISTEMA = new ResponsableDelCambio(null, ROL_SISTEMA);

    private static final ThreadLocal<ResponsableDelCambio> DEL_HILO = new ThreadLocal<>();

    public static ResponsableDelCambio actual() {
        ResponsableDelCambio responsable = DEL_HILO.get();
        return responsable == null ? SISTEMA : responsable;
    }

    public static Contexto mientras(ResponsableDelCambio responsable) {
        ResponsableDelCambio anterior = DEL_HILO.get();
        DEL_HILO.set(responsable == null ? SISTEMA : responsable);
        return () -> {
            if (anterior == null) {
                DEL_HILO.remove();
            } else {
                DEL_HILO.set(anterior);
            }
        };
    }

    public static Runnable propagado(Runnable tarea) {
        ResponsableDelCambio responsable = DEL_HILO.get();
        if (responsable == null) {
            return tarea;
        }
        return () -> {
            try (Contexto ignorado = mientras(responsable)) {
                tarea.run();
            }
        };
    }

    public interface Contexto extends AutoCloseable {
        @Override
        void close();
    }
}
