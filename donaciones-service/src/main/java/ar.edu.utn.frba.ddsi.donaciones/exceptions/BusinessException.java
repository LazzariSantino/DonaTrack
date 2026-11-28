package ar.edu.utn.frba.ddsi.donaciones.exceptions;

public class BusinessException extends RuntimeException {
    private final String campo;

    public BusinessException(String message) {
        this(null, message);
    }

    public BusinessException(String campo, String message) {
        super(message);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
