package ar.edu.utn.frba.ddsi.front.dto.registro;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record CalleYNumero(String calle, int altura) {
    private static final Pattern FORMA = Pattern.compile("^(.+?)\\s+(\\d{1,6})$");

    public static Optional<CalleYNumero> de(String texto) {
        if (texto == null) {
            return Optional.empty();
        }
        Matcher m = FORMA.matcher(texto.trim());
        if (!m.matches() || Integer.parseInt(m.group(2)) <= 0) {
            return Optional.empty();
        }
        return Optional.of(new CalleYNumero(m.group(1).trim(), Integer.parseInt(m.group(2))));
    }
}
