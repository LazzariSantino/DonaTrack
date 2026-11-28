package ar.edu.utn.frba.ddsi.front.exceptions;

import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RechazoDelServicioException extends RuntimeException {
    private static final Pattern MENSAJE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern CAMPO = Pattern.compile("\"campo\"\\s*:\\s*\"([^\"]*)\"");

    private final String campo;

    public RechazoDelServicioException(String mensaje, Throwable causa) {
        this(mensaje, null, causa);
    }

    private RechazoDelServicioException(String mensaje, String campo, Throwable causa) {
        super(mensaje, causa);
        this.campo = campo;
    }

    public static RechazoDelServicioException de(WebClientResponseException e) {
        String cuerpo = e.getResponseBodyAsString();
        Matcher m = MENSAJE.matcher(cuerpo);
        String mensaje = m.find() ? m.group(1).replace("\\\"", "\"") : "El servicio rechazó el pedido";
        Matcher c = CAMPO.matcher(cuerpo);
        return new RechazoDelServicioException(mensaje, c.find() ? c.group(1) : null, e);
    }

    public static boolean esRechazo(WebClientResponseException e) {
        return e.getStatusCode().value() == 400 || e.getStatusCode().value() == 409;
    }

    public Optional<String> campo() {
        return Optional.ofNullable(campo);
    }
}
