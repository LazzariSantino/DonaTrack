package ar.edu.utn.frba.ddsi.front.dto.donante;

import java.util.List;

public record DonanteResponse(
        Long id,
        String medioDeContacto,
        DetalleDonanteResponse detalle,
        List<MedioDeContactoResponse> mediosDeContacto) {

    public List<MedioDeContactoResponse> medios() {
        return mediosDeContacto == null ? List.of() : mediosDeContacto;
    }

    public MedioDeContactoResponse medioPredeterminado() {
        return this.medios().stream().filter(MedioDeContactoResponse::predeterminado).findFirst().orElse(null);
    }

    public boolean tieneUnSoloMedio() {
        return this.medios().size() == 1;
    }

    public String nombreVisible() {
        if (detalle == null) {
            return "Donante";
        }
        if (!detalle.esHumana()) {
            return detalle.razonSocial();
        }
        return detalle.apellido() == null || detalle.apellido().isBlank()
                ? detalle.nombre() : detalle.nombre() + " " + detalle.apellido();
    }

    public String iniciales() {
        String[] partes = this.nombreVisible().trim().split("\\s+");
        if (partes.length >= 2) {
            return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
        }
        return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
    }
}
