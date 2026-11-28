package ar.edu.utn.frba.ddsi.front.views;

import jakarta.servlet.http.HttpSession;

import java.io.Serializable;
import java.util.Optional;

public record RegistroConGoogle(String idToken, String correo, String nombre, String apellido) implements Serializable {

    private static final String CLAVE = "registroConGoogle";

    public void guardarEn(HttpSession sesion) {
        sesion.setAttribute(CLAVE, this);
    }

    public static Optional<RegistroConGoogle> de(HttpSession sesion) {
        return Optional.ofNullable((RegistroConGoogle) sesion.getAttribute(CLAVE));
    }

    public static void olvidar(HttpSession sesion) {
        sesion.removeAttribute(CLAVE);
    }
}
