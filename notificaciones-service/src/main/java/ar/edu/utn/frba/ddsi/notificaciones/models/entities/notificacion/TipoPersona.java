package ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion;

import java.util.Set;

public final class TipoPersona {

    public static final String DONANTE = "DONANTE";
    public static final String ENTIDAD = "ENTIDAD";
    public static final String ADMIN = "ADMIN";

    public static final Long ADMINISTRACION = 0L;

    private static final Set<String> VALIDOS = Set.of(DONANTE, ENTIDAD, ADMIN);

    private TipoPersona() {
    }

    public static boolean esValido(String tipoPersona) {
        return tipoPersona != null && VALIDOS.contains(tipoPersona.trim().toUpperCase());
    }

    public static String admitidos() {
        return String.join(", ", DONANTE, ENTIDAD, ADMIN);
    }

    public static String normalizar(String tipoPersona) {
        return tipoPersona == null ? null : tipoPersona.trim().toUpperCase();
    }
}
