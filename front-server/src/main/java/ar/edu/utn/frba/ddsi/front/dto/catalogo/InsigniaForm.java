package ar.edu.utn.frba.ddsi.front.dto.catalogo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class InsigniaForm {
    @NotBlank(message = "Poné un nombre para la insignia")
    @Size(max = 255, message = "El nombre no puede superar los 255 caracteres")
    private String nombre;

    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
    private String descripcion;

    public static InsigniaForm de(InsigniaDelCatalogoResponse insignia) {
        InsigniaForm form = new InsigniaForm();
        form.nombre = insignia.nombre();
        form.descripcion = insignia.descripcion();
        return form;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}
