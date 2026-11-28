package ar.edu.utn.frba.ddsi.front.dto.donante;

import ar.edu.utn.frba.ddsi.front.dto.registro.CalleYNumero;
import jakarta.validation.constraints.NotBlank;

import java.util.LinkedHashMap;
import java.util.Map;

public class PerfilForm {
    private String genero;
    private String direccion;
    private String piso;
    private String localidad;
    private String provincia;
    private String codigoPostal;

    @NotBlank(message = "Indicá un correo o un teléfono para los avisos")
    private String medioDeContacto;

    public static PerfilForm de(DonanteResponse donante) {
        PerfilForm form = new PerfilForm();
        form.medioDeContacto = donante.medioDeContacto();
        DetalleDonanteResponse detalle = donante.detalle();
        if (detalle != null && detalle.esHumana()) {
            form.genero = detalle.genero();
            form.direccion = detalle.calle() == null ? null
                    : (detalle.calle() + " " + (detalle.altura() == null ? "" : detalle.altura())).trim();
            form.piso = detalle.piso() == null ? null : String.valueOf(detalle.piso());
            form.localidad = detalle.localidad();
            form.provincia = detalle.provincia();
            form.codigoPostal = detalle.codPostal();
        }
        return form;
    }

    public Map<String, String> datosFaltantes(boolean esHumana) {
        Map<String, String> faltan = new LinkedHashMap<>();
        if (!esHumana) {
            return faltan;
        }
        if (genero == null || genero.isBlank()) {
            faltan.put("genero", "Elegí una opción");
        }
        if (direccion == null || direccion.isBlank()) {
            faltan.put("direccion", "La dirección es obligatoria");
        } else if (CalleYNumero.de(direccion).isEmpty()) {
            faltan.put("direccion", "Escribí la calle y la altura, por ejemplo Av. Medrano 951");
        }
        if (localidad == null || localidad.isBlank()) {
            faltan.put("localidad", "La localidad es obligatoria");
        }
        if (provincia == null || provincia.isBlank()) {
            faltan.put("provincia", "La provincia es obligatoria");
        }
        if (codigoPostal == null || codigoPostal.isBlank()) {
            faltan.put("codigoPostal", "El código postal es obligatorio");
        }
        return faltan;
    }

    public String medioNormalizado() {
        String medio = medioDeContacto.trim();
        return medio.contains("@") ? medio : medio.replaceAll("[^0-9+]", "");
    }

    public Integer pisoComoNumero() {
        if (piso == null || piso.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(piso.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getPiso() {
        return piso;
    }

    public void setPiso(String piso) {
        this.piso = piso;
    }

    public String getLocalidad() {
        return localidad;
    }

    public void setLocalidad(String localidad) {
        this.localidad = localidad;
    }

    public String getProvincia() {
        return provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public void setCodigoPostal(String codigoPostal) {
        this.codigoPostal = codigoPostal;
    }

    public String getMedioDeContacto() {
        return medioDeContacto;
    }

    public void setMedioDeContacto(String medioDeContacto) {
        this.medioDeContacto = medioDeContacto;
    }
}
