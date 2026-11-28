package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

// Falla en una llamada a otro servicio.
public class IntegracionException extends RuntimeException {
    public IntegracionException(String message, Throwable cause) {
        super(message, cause);
    }
}
