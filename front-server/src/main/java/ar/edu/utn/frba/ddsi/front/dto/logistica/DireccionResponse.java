package ar.edu.utn.frba.ddsi.front.dto.logistica;

public record DireccionResponse(
        String calle,
        Integer altura,
        Integer piso,
        String departamento,
        String localidad,
        String provincia,
        String codPostal,
        Double latitud,
        Double longitud) {

    public String enUnaLinea() {
        return calle + " " + altura + ", " + localidad;
    }
}
