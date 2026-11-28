package ar.edu.utn.frba.ddsi.common.contactos;

import java.util.Objects;
import java.util.regex.Pattern;

public class ContactoEmail implements MedioDeContacto {
    private static final Pattern FORMATO = Pattern.compile(
            "^[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+$", Pattern.UNICODE_CHARACTER_CLASS);

    private final String email;

    public ContactoEmail(String direccionEmail) {
        if(!this.esDestinoValido(direccionEmail)){
            throw new IllegalArgumentException("Dirección de correo electrónico no válida");
        }
        this.email = direccionEmail;
    }

    public static boolean esValido(String direccionEmail) {
        return direccionEmail != null && FORMATO.matcher(direccionEmail).matches();
    }

    @Override
    public boolean esDestinoValido(String direccionEmail) {
        return esValido(direccionEmail);
    }

    @Override
    public String getValor() {
        return this.email;
    }

    @Override
    public String getTipo() {
        return "EMAIL";
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) return true;
        if (!(otro instanceof ContactoEmail contacto)) return false;
        return this.email.equalsIgnoreCase(contacto.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getTipo(), this.email.toLowerCase());
    }
}
