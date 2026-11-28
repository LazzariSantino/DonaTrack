package ar.edu.utn.frba.ddsi.front.exceptions;

public class SesionVencidaException extends RuntimeException {
    public SesionVencidaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
