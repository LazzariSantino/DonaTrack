package ar.edu.utn.frba.ddsi.front.dto.logistica;

public record ChoferResponse(
        Long legajo,
        String nombre,
        String apellido,
        String camionId,
        String patente) {

    public String nombreCompleto() {
        return nombre + " " + apellido;
    }

    public boolean tieneCamion() {
        return camionId != null;
    }
}
