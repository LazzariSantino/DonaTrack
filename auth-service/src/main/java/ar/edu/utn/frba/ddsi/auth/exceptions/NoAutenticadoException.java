package ar.edu.utn.frba.ddsi.auth.exceptions;

public class NoAutenticadoException extends RuntimeException {
    public NoAutenticadoException(String message) {
        super(message);
    }
}
