package ar.edu.utn.frba.ddsi.front.dto.donacion;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

// Una fila del formulario de recepción: un bien del lote, con su foto opcional.
public class BienForm {
    private String categoria;
    @NotNull(message = "Elegí la subcategoría del bien")
    private Long subcategoriaId;
    @NotBlank(message = "Contá qué bien es")
    @Size(max = 255, message = "La descripción puede tener hasta 255 caracteres")
    private String descripcion;
    @NotNull(message = "Indicá la cantidad")
    @Positive(message = "La cantidad tiene que ser mayor a cero")
    private Double cantidad;
    @NotBlank(message = "Elegí la unidad")
    private String unidad;
    private String estadoFisico = "NUEVO";
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @FutureOrPresent(message = "La fecha de vencimiento ya pasó: no se puede recibir un bien vencido")
    private LocalDate fechaDeVencimiento;
    private MultipartFile foto;

    public boolean esUsado() {
        return "USADO".equals(estadoFisico);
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

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Double getCantidad() {
        return cantidad;
    }

    public void setCantidad(Double cantidad) {
        this.cantidad = cantidad;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public String getEstadoFisico() {
        return estadoFisico;
    }

    public void setEstadoFisico(String estadoFisico) {
        this.estadoFisico = estadoFisico;
    }

    public LocalDate getFechaDeVencimiento() {
        return fechaDeVencimiento;
    }

    public void setFechaDeVencimiento(LocalDate fechaDeVencimiento) {
        this.fechaDeVencimiento = fechaDeVencimiento;
    }

    public MultipartFile getFoto() {
        return foto;
    }

    public void setFoto(MultipartFile foto) {
        this.foto = foto;
    }
}
