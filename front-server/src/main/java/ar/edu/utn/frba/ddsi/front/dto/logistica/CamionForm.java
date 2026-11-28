package ar.edu.utn.frba.ddsi.front.dto.logistica;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public class CamionForm {
    @NotBlank(message = "La patente es obligatoria")
    private String patente;

    @NotBlank(message = "Indicá la marca y el modelo")
    private String marcaYModelo;

    @NotNull(message = "Indicá el volumen de carga")
    @Positive(message = "El volumen tiene que ser mayor a cero")
    private Double capacidadVolumen;

    @NotNull(message = "Indicá el peso máximo")
    @Positive(message = "El peso tiene que ser mayor a cero")
    private Double capacidadDeCarga;

    @NotBlank(message = "Indicá la altura útil")
    @Pattern(regexp = "\\d{1,2}([.,]\\d{1,2})?", message = "Escribila en metros, por ejemplo 2,60")
    private String altura;

    public static CamionForm de(CamionResponse camion) {
        CamionForm form = new CamionForm();
        form.patente = camion.patente();
        form.marcaYModelo = ((camion.marca() == null ? "" : camion.marca()) + " "
                + (camion.modelo() == null ? "" : camion.modelo())).trim();
        form.capacidadVolumen = camion.capacidadVolumen();
        form.capacidadDeCarga = camion.capacidadDeCarga();
        form.altura = camion.alturaEnMetros();
        return form;
    }

    public String getMarca() {
        return this.partesDeMarcaYModelo()[0];
    }

    public String getModelo() {
        String[] partes = this.partesDeMarcaYModelo();
        return partes.length > 1 ? partes[1] : "";
    }

    private String[] partesDeMarcaYModelo() {
        return marcaYModelo == null ? new String[]{""} : marcaYModelo.trim().split("\\s+", 2);
    }

    public Double getAlturaEnMetros() {
        return altura == null ? null : Double.valueOf(altura.trim().replace(',', '.'));
    }

    public String getPatente() {
        return patente;
    }

    public void setPatente(String patente) {
        this.patente = patente;
    }

    public String getMarcaYModelo() {
        return marcaYModelo;
    }

    public void setMarcaYModelo(String marcaYModelo) {
        this.marcaYModelo = marcaYModelo;
    }

    public Double getCapacidadVolumen() {
        return capacidadVolumen;
    }

    public void setCapacidadVolumen(Double capacidadVolumen) {
        this.capacidadVolumen = capacidadVolumen;
    }

    public Double getCapacidadDeCarga() {
        return capacidadDeCarga;
    }

    public void setCapacidadDeCarga(Double capacidadDeCarga) {
        this.capacidadDeCarga = capacidadDeCarga;
    }

    public String getAltura() {
        return altura;
    }

    public void setAltura(String altura) {
        this.altura = altura;
    }
}
