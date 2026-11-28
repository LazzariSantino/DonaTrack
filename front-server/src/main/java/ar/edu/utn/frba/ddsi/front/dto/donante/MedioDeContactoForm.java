package ar.edu.utn.frba.ddsi.front.dto.donante;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoFactory;
import jakarta.validation.constraints.NotBlank;

public class MedioDeContactoForm {
    @NotBlank(message = "Elegí el tipo de medio")
    private String tipo;

    @NotBlank(message = "Escribí el correo o el número")
    private String valor;

    public String valorNormalizado() {
        String limpio = valor.trim();
        return "EMAIL".equals(tipo) ? limpio : limpio.replaceAll("[^0-9+]", "");
    }

    public String problemaDelValor() {
        try {
            ContactoFactory.crearContacto(tipo, this.valorNormalizado());
            return null;
        } catch (IllegalArgumentException e) {
            return "EMAIL".equals(tipo) ? "Escribí un correo, por ejemplo juanperez@gmail.com"
                    : "Escribí el número con código de área, por ejemplo 11 5555-1234";
        }
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getValor() {
        return valor;
    }

    public void setValor(String valor) {
        this.valor = valor;
    }
}
