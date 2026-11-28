package ar.edu.utn.frba.ddsi.donaciones.models.converters;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CondicionDelBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Durable;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Perecedero;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class CondicionDelBienConverter implements AttributeConverter<CondicionDelBien, String> {
    @Override
    public String convertToDatabaseColumn(CondicionDelBien condicion) {
        if (condicion == null) {
            return null;
        }
        return switch (condicion) {
            case Perecedero ignorado -> "PERECEDERO";
            case Durable ignorado -> "DURABLE";
            default -> throw new IllegalArgumentException(
                    "Condición del bien sin mapeo: " + condicion.getClass().getSimpleName());
        };
    }

    @Override
    public CondicionDelBien convertToEntityAttribute(String valor) {
        if (valor == null) {
            return null;
        }
        return switch (valor) {
            case "PERECEDERO" -> new Perecedero();
            case "DURABLE" -> new Durable();
            default -> throw new IllegalArgumentException("Condición del bien desconocida: " + valor);
        };
    }
}
