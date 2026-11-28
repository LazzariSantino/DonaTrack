package ar.edu.utn.frba.ddsi.common.contactos;

import java.util.Objects;

public class ContactoSMS implements MedioDeContacto {
    private final String numeroTelefono;

    public ContactoSMS(String telefono) {
        if(!this.esDestinoValido(telefono)){
            throw new IllegalArgumentException("Número de teléfono no válido");
        }
        this.numeroTelefono = NumeroDeTelefono.normalizar(telefono);
    }

    @Override
    public boolean esDestinoValido(String telefono) {
        return NumeroDeTelefono.esValido(telefono);
    }

    @Override
    public String getValor() {
        return this.numeroTelefono;
    }

    @Override
    public String getTipo() {
        return "SMS";
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) return true;
        if (!(otro instanceof ContactoSMS contacto)) return false;
        return this.numeroTelefono.equalsIgnoreCase(contacto.numeroTelefono);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getTipo(), this.numeroTelefono.toLowerCase());
    }
}
