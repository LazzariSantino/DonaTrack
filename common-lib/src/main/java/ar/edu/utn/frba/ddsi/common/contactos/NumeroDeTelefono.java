package ar.edu.utn.frba.ddsi.common.contactos;

import java.util.regex.Pattern;

// Un número se puede escribir con espacios, guiones, puntos o paréntesis, como en
// "+54 11 5555-1234"; se valida y se guarda sin ellos, con el + del código de país si lo trae.
public final class NumeroDeTelefono {
    private static final Pattern SEPARADORES = Pattern.compile("[\\s.()\\-]");
    private static final Pattern FORMATO = Pattern.compile("^\\+?\\d{10,15}$");

    private NumeroDeTelefono() {
    }

    public static String normalizar(String telefono) {
        return telefono == null ? null : SEPARADORES.matcher(telefono.trim()).replaceAll("");
    }

    public static boolean esValido(String telefono) {
        String normalizado = normalizar(telefono);
        return normalizado != null && FORMATO.matcher(normalizado).matches();
    }
}
