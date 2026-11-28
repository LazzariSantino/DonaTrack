package ar.edu.utn.frba.ddsi.front.dto.catalogo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class MisionForm {
    @NotBlank(message = "Poné un nombre para la misión")
    @Size(max = 255, message = "El nombre no puede superar los 255 caracteres")
    private String nombre;

    @NotBlank(message = "Contá qué tiene que hacer el donante")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
    private String descripcion;

    @NotNull(message = "Elegí el tipo de misión")
    private TipoDeMision estrategia;

    @NotNull(message = "Indicá el objetivo")
    @Min(value = 1, message = "El objetivo tiene que ser mayor a cero")
    private Integer objetivo;

    @NotNull(message = "Elegí la insignia que otorga la misión")
    private Long insigniaId;

    private Integer posicion;

    public static MisionForm de(MisionDelCatalogoResponse mision) {
        MisionForm form = new MisionForm();
        form.nombre = mision.nombre();
        form.descripcion = mision.descripcion();
        form.estrategia = mision.tipo();
        form.objetivo = mision.objetivo();
        form.insigniaId = mision.insigniaId();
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

    public TipoDeMision getEstrategia() {
        return estrategia;
    }

    public void setEstrategia(TipoDeMision estrategia) {
        this.estrategia = estrategia;
    }

    public Integer getObjetivo() {
        return objetivo;
    }

    public void setObjetivo(Integer objetivo) {
        this.objetivo = objetivo;
    }

    public Long getInsigniaId() {
        return insigniaId;
    }

    public void setInsigniaId(Long insigniaId) {
        this.insigniaId = insigniaId;
    }

    public Integer getPosicion() {
        return posicion;
    }

    public void setPosicion(Integer posicion) {
        this.posicion = posicion;
    }
}
