package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

public class CanalNoDisponibleException extends RuntimeException {
    private final boolean sinIntentar;

    public CanalNoDisponibleException(String mensaje, Throwable causa, boolean sinIntentar) {
        super(mensaje, causa);
        this.sinIntentar = sinIntentar;
    }

    public boolean sinIntentar() {
        return sinIntentar;
    }
}
