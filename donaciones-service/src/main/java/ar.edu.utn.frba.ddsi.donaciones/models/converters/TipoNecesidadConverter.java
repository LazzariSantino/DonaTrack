package ar.edu.utn.frba.ddsi.donaciones.models.converters;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoExtraordinaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoRecurrente;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

// El tipo de necesidad no tiene estado: se guarda el nombre en la columna discriminadora
// y se reconstruye el objeto al hidratar, igual que EstrategiaMisionConverter en incentivos.
// Así TipoNecesidad sigue siendo una interfaz y sus implementaciones, clases sin anotaciones.
@Converter(autoApply = true)
public class TipoNecesidadConverter implements AttributeConverter<TipoNecesidad, String> {
    @Override
    public String convertToDatabaseColumn(TipoNecesidad tipo) {
        if (tipo == null) {
            return null;
        }
        return switch (tipo) {
            case TipoRecurrente ignorado -> "RECURRENTE";
            case TipoExtraordinaria ignorado -> "EXTRAORDINARIA";
            default -> throw new IllegalArgumentException(
                    "Tipo de necesidad sin mapeo: " + tipo.getClass().getSimpleName());
        };
    }

    @Override
    public TipoNecesidad convertToEntityAttribute(String valor) {
        if (valor == null) {
            return null;
        }
        return switch (valor) {
            case "RECURRENTE" -> new TipoRecurrente();
            case "EXTRAORDINARIA" -> new TipoExtraordinaria();
            default -> throw new IllegalArgumentException("Tipo de necesidad desconocido en la base: " + valor);
        };
    }
}
