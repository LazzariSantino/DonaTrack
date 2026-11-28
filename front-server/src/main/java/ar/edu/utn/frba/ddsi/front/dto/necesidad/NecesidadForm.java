package ar.edu.utn.frba.ddsi.front.dto.necesidad;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class NecesidadForm {

    private Long id;

    @NotBlank(message = "Contá qué necesitás")
    private String descripcion;

    // Sólo para la extraordinaria: por qué se pide.
    private String motivo;

    private String categoria;
    @NotNull(message = "Elegí la subcategoría del bien")
    private Long subcategoriaId;

    @NotNull(message = "Indicá cuánto necesitás")
    @Positive(message = "La cantidad tiene que ser mayor a cero")
    private Double cantidadRequerida;

    @NotBlank(message = "Elegí la unidad")
    private String unidad = "UNIDADES";

    @NotBlank(message = "Elegí si es puntual o se repite")
    private String tipoNecesidad = "EXTRAORDINARIA";

    private String frecuenciaNombre;
    private Integer frecuenciaDias;

    public static NecesidadForm de(NecesidadResponse necesidad) {
        NecesidadForm form = new NecesidadForm();
        form.id = necesidad.id();
        form.descripcion = necesidad.descripcion();
        form.motivo = necesidad.motivo();
        form.categoria = necesidad.categoriaNombre();
        form.subcategoriaId = necesidad.subcategoria();
        form.cantidadRequerida = necesidad.cantidadRequerida();
        form.unidad = necesidad.unidad();
        form.setTipoNecesidad(necesidad.tipoNecesidad());
        form.frecuenciaNombre = necesidad.frecuencia();
        form.frecuenciaDias = necesidad.frecuenciaDias();
        return form;
    }

    public boolean esRecurrente() {
        return "RECURRENTE".equals(tipoNecesidad);
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    @AssertTrue(message = "Contá el motivo de la necesidad (por ejemplo, una inundación)")
    public boolean isMotivoIndicado() {
        return this.esRecurrente() || (motivo != null && !motivo.isBlank());
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public Long getSubcategoriaId() {
        return subcategoriaId;
    }

    public void setSubcategoriaId(Long subcategoriaId) {
        this.subcategoriaId = subcategoriaId;
    }

    public Double getCantidadRequerida() {
        return cantidadRequerida;
    }

    public void setCantidadRequerida(Double cantidadRequerida) {
        this.cantidadRequerida = cantidadRequerida;
    }

    public String getTipoNecesidad() {
        return tipoNecesidad;
    }

    public void setTipoNecesidad(String tipoNecesidad) {
        this.tipoNecesidad = tipoNecesidad == null || tipoNecesidad.isBlank()
                ? "EXTRAORDINARIA" : tipoNecesidad;
    }

    public String getFrecuenciaNombre() {
        if (frecuenciaNombre != null && !frecuenciaNombre.isBlank()) {
            return frecuenciaNombre;
        }
        if (frecuenciaDias == null) {
            return null;
        }
        return switch (frecuenciaDias) {
            case 7 -> "Semanal";
            case 15 -> "Quincenal";
            case 30 -> "Mensual";
            default -> "Cada " + frecuenciaDias + " días";
        };
    }

    @AssertTrue(message = "Elegí cada cuánto se repite")
    public boolean isPeriodoElegido() {
        return !this.esRecurrente() || (frecuenciaDias != null && frecuenciaDias > 0);
    }

    public void setFrecuenciaNombre(String frecuenciaNombre) {
        this.frecuenciaNombre = frecuenciaNombre;
    }

    public Integer getFrecuenciaDias() {
        return frecuenciaDias;
    }

    public void setFrecuenciaDias(Integer frecuenciaDias) {
        this.frecuenciaDias = frecuenciaDias;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
