package ar.edu.utn.frba.ddsi.front.dto.entidad;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoFactory;
import ar.edu.utn.frba.ddsi.front.dto.registro.CalleYNumero;
import jakarta.validation.constraints.NotBlank;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class EntidadPerfilForm {
    private String direccion;
    private String departamento;
    private String localidad;
    private String provincia;
    private String codigoPostal;

    // EMAIL, SMS o WHATSAPP: lo elige la entidad, porque un número puede ser de SMS o de WhatsApp.
    @NotBlank(message = "Elegí por dónde avisarle a la entidad")
    private String tipoMedioDeContacto;

    @NotBlank(message = "Indicá un correo o un teléfono de la entidad")
    private String medioDeContacto;


    public static EntidadPerfilForm de(EntidadResponse entidad) {
        EntidadPerfilForm form = new EntidadPerfilForm();
        form.direccion = entidad.calle() == null ? null
                : (entidad.calle() + " " + (entidad.altura() == null ? "" : entidad.altura())).trim();
        form.departamento = entidad.departamento();
        form.localidad = entidad.localidad();
        form.provincia = entidad.provincia();
        form.codigoPostal = entidad.codPostal();
        form.medioDeContacto = entidad.medioDeContacto();
        form.tipoMedioDeContacto = entidad.tipoMedioDeContacto();
        return form;
    }

    public Map<String, String> datosFaltantes() {
        Map<String, String> faltan = new LinkedHashMap<>();
        if (direccion == null || direccion.isBlank()) {
            faltan.put("direccion", "La dirección es obligatoria");
        } else if (CalleYNumero.de(direccion).isEmpty()) {
            faltan.put("direccion", "Escribí la calle y la altura, por ejemplo Av. Amancio Alcorta 2340");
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
        String problemaDelMedio = this.problemaDelMedio();
        if (problemaDelMedio != null) {
            faltan.put("medioDeContacto", problemaDelMedio);
        }
        return faltan;
    }

    public CalleYNumero calleYNumero() {
        return CalleYNumero.de(direccion).orElseThrow();
    }

    public String medioNormalizado() {
        String medio = medioDeContacto.trim();
        return "EMAIL".equals(tipoMedioDeContacto) ? medio : medio.replaceAll("[^0-9+]", "");
    }

    // El valor tiene que corresponder al tipo elegido: un correo para EMAIL, un número para SMS y WhatsApp.
    private String problemaDelMedio() {
        if (tipoMedioDeContacto == null || tipoMedioDeContacto.isBlank() || medioDeContacto == null || medioDeContacto.isBlank()) {
            return null;
        }
        try {
            ContactoFactory.crearContacto(tipoMedioDeContacto, this.medioNormalizado());
            return null;
        } catch (IllegalArgumentException e) {
            return "EMAIL".equals(tipoMedioDeContacto) ? "Escribí un correo, por ejemplo comedor@gmail.com"
                    : "Escribí el número con código de área, por ejemplo 11 4300-0000";
        }
    }

    public boolean mudaLaDireccion(EntidadResponse actual) {
        CalleYNumero nueva = this.calleYNumero();
        return !mismo(nueva.calle(), actual.calle())
                || !Objects.equals(nueva.altura(), actual.altura())
                || !mismo(localidad, actual.localidad())
                || !mismo(provincia, actual.provincia());
    }

    private static boolean mismo(String uno, String otro) {
        return uno != null && otro != null && uno.trim().equalsIgnoreCase(otro.trim());
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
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

    public String getTipoMedioDeContacto() {
        return tipoMedioDeContacto;
    }

    public void setTipoMedioDeContacto(String tipoMedioDeContacto) {
        this.tipoMedioDeContacto = tipoMedioDeContacto;
    }

}
