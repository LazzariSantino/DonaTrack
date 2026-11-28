package ar.edu.utn.frba.ddsi.front.dto.entidad;

import java.util.List;

public record EntidadResponse(
        Long id,
        String tipo,
        String razonSocial,
        String calle,
        Integer altura,
        Integer piso,
        String departamento,
        String localidad,
        String provincia,
        String codPostal,
        String medioDeContacto,
        List<String> correosPersonasRepresentantes,
        Double latitud,
        Double longitud,
        // EMAIL, SMS o WHATSAPP.
        String tipoMedioDeContacto) {

    public String direccion() {
        return calle + " " + altura + ", " + localidad + ", " + provincia;
    }

    public String ubicacion() {
        return localidad + ", " + provincia;
    }

    public String tipoLegible() {
        if (tipo == null) {
            return "Entidad";
        }
        return switch (tipo) {
            case "COMEDOR_COMUNITARIO" -> "Comedor";
            case "MERENDERO" -> "Merendero";
            case "ESCUELA" -> "Escuela";
            case "HOSPITAL_PUBLICO" -> "Salud";
            case "ONG_ASOCIADA" -> "ONG";
            default -> tipo;
        };
    }

    public String claseDelChip() {
        if (tipo == null) {
            return "p-info";
        }
        return switch (tipo) {
            case "COMEDOR_COMUNITARIO", "MERENDERO" -> "p-warn";
            case "ESCUELA" -> "p-info";
            case "HOSPITAL_PUBLICO" -> "p-ok";
            default -> "p-mute";
        };
    }

    public String claseDeLaFoto() {
        if (tipo == null) {
            return "bg-sky";
        }
        return switch (tipo) {
            case "COMEDOR_COMUNITARIO", "MERENDERO" -> "bg-gold";
            case "ESCUELA" -> "bg-sky";
            case "HOSPITAL_PUBLICO" -> "bg-teal";
            default -> "bg-coral";
        };
    }

    public boolean tieneCoordenadas() {
        return latitud != null && longitud != null;
    }

    public boolean medioEsCorreo() {
        if (tipoMedioDeContacto != null) {
            return "EMAIL".equals(tipoMedioDeContacto);
        }
        return medioDeContacto != null && medioDeContacto.contains("@");
    }
}
