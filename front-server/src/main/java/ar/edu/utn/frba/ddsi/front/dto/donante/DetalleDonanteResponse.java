package ar.edu.utn.frba.ddsi.front.dto.donante;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.Period;
import java.util.Locale;

public record DetalleDonanteResponse(
        String type,
        String nombre,
        String apellido,
        String tipoDocumento,
        String documento,
        String razonSocial,
        String rubro,
        String cuit,
        LocalDate fechaDeNacimiento,
        String calle,
        Integer altura,
        String localidad,
        String genero,
        Integer piso,
        String departamento,
        String provincia,
        String codPostal,
        String tipo) {

    public boolean esHumana() {
        return "humana".equals(type);
    }

    public String identificacion() {
        if (!this.esHumana()) {
            return "CUIT " + (cuit == null ? "—" : cuit) + (rubro == null || rubro.isBlank() ? "" : " · " + rubro);
        }
        String edad = fechaDeNacimiento == null ? ""
                : " · " + Period.between(fechaDeNacimiento, LocalDate.now()).getYears() + " años";
        return this.documentoEnPalabras() + edad;
    }

    private String documentoEnPalabras() {
        if (documento == null) {
            return "DNI —";
        }
        return TipoDocumento.de(tipoDocumento)
                .filter(tipo -> tipo != TipoDocumento.DNI)
                .map(tipo -> Character.toUpperCase(tipo.etiqueta().charAt(0)) + tipo.etiqueta().substring(1) + " " + documento)
                .orElse("DNI " + this.conPuntos(documento));
    }

    public String direccion() {
        if (calle == null) {
            return "Sin dirección cargada";
        }
        return calle + (altura == null ? "" : " " + altura) + (localidad == null ? "" : ", " + localidad);
    }

    private String conPuntos(String numero) {
        try {
            return NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-AR")).format(Long.parseLong(numero));
        } catch (NumberFormatException e) {
            return numero;
        }
    }
}
