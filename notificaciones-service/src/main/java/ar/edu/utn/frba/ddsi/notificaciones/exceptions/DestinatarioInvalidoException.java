package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

public class DestinatarioInvalidoException extends RuntimeException {
    public DestinatarioInvalidoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
