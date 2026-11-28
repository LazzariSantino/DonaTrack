package ar.edu.utn.frba.ddsi.front.dto;

public record PerfilResponse(String rol, Long personaId) {

    public String etiqueta() {
        return switch (rol) {
            case "DONANTE" -> "Donante";
            case "ENTIDAD" -> "Entidad beneficiaria";
            case "ADMIN" -> "Administración";
            case "CHOFER" -> "Chofer";
            default -> rol;
        };
    }
}
