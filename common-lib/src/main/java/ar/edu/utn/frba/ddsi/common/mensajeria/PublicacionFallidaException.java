package ar.edu.utn.frba.ddsi.common.mensajeria;

public class PublicacionFallidaException extends RuntimeException {
    public PublicacionFallidaException(String mensaje) {
        super(mensaje);
    }

    public PublicacionFallidaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
