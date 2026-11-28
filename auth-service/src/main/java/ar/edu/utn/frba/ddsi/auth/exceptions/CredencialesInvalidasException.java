package ar.edu.utn.frba.ddsi.auth.exceptions;

// Email o contraseña incorrectos, o un refresh token inválido o vencido.
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException(String message) {
        super(message);
    }
}
