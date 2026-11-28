package ar.edu.utn.frba.ddsi.incentivos.models.converters;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaCompletitud;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaDonacionExitosa;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaHabilDonador;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaMision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaRacha;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

// Las estrategias no tienen estado: se guarda el nombre y se reconstruye el objeto al hidratar.
@Converter(autoApply = true)
public class EstrategiaMisionConverter implements AttributeConverter<EstrategiaMision, String> {
    @Override
    public String convertToDatabaseColumn(EstrategiaMision estrategia) {
        if (estrategia == null) {
            return null;
        }
        return switch (estrategia) {
            case EstrategiaRacha ignorada -> "RACHA";
            case EstrategiaCompletitud ignorada -> "COMPLETITUD";
            case EstrategiaHabilDonador ignorada -> "HABIL_DONADOR";
            case EstrategiaDonacionExitosa ignorada -> "DONACION_EXITOSA";
            default -> throw new IllegalArgumentException(
                    "Estrategia sin mapeo: " + estrategia.getClass().getSimpleName());
        };
    }

    @Override
    public EstrategiaMision convertToEntityAttribute(String valor) {
        if (valor == null) {
            return null;
        }
        return switch (valor) {
            case "RACHA" -> new EstrategiaRacha();
            case "COMPLETITUD" -> new EstrategiaCompletitud();
            case "HABIL_DONADOR" -> new EstrategiaHabilDonador();
            case "DONACION_EXITOSA" -> new EstrategiaDonacionExitosa();
            default -> throw new IllegalArgumentException("Estrategia desconocida en la base: " + valor);
        };
    }
}
