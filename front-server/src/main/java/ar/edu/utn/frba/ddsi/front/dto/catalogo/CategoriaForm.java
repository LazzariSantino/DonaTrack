package ar.edu.utn.frba.ddsi.front.dto.catalogo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CategoriaForm {
    @NotBlank(message = "Poné un nombre para la categoría")
    @Size(max = 255, message = "El nombre no puede superar los 255 caracteres")
    private String nombre;

    private Integer posicion;

    public static CategoriaForm de(CategoriaDelCatalogoResponse categoria) {
        CategoriaForm form = new CategoriaForm();
        form.nombre = categoria.nombre();
        return form;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getPosicion() {
        return posicion;
    }

    public void setPosicion(Integer posicion) {
        this.posicion = posicion;
    }
}
