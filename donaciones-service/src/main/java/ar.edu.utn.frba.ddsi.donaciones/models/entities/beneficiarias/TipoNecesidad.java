package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;

import java.time.LocalDateTime;
import java.util.List;

// Estrategia sin estado: la recurrencia (frecuencia y fechaInicio) vive en la Necesidad,
// que es la que el DER modela con esas columnas. Se persiste con un AttributeConverter
// en la columna discriminadora 'tipo', así que las implementaciones no llevan anotaciones.
public interface TipoNecesidad {

    // Desde cuándo cuenta lo recibido: la extraordinaria no tiene períodos y cuenta todo.
    default LocalDateTime inicioDelPeriodo(Necesidad necesidad) {
        return null;
    }

    // Cuándo vuelve a pedir la cantidad objetivo. La extraordinaria no se renueva.
    default LocalDateTime proximaRenovacion(Necesidad necesidad) {
        return null;
    }

    default double cantidadRecibida(Necesidad necesidad) {
        LocalDateTime desde = this.inicioDelPeriodo(necesidad);
        return necesidad.getAsignaciones().stream()
                .filter(asignacion -> asignacion.fueRecibidaDesde(desde))
                .mapToDouble(Asignacion::cantidadAsignada)
                .sum();
    }

    // Sólo tiene sentido en la recurrente, y sólo si ya pasó al menos un período.
    default Double cantidadRecibidaEnElPeriodoAnterior(Necesidad necesidad) {
        return null;
    }

    default Boolean estaSatisfecha(Necesidad necesidad) {
        return this.cantidadRecibida(necesidad) >= necesidad.getCantidadRequerida();
    }

    // La extraordinaria termina cuando llega todo; la recurrente vuelve a pedir en el período siguiente.
    default boolean terminoSuPedido(Necesidad necesidad) {
        return this.estaSatisfecha(necesidad);
    }

    default List<PeriodoCumplido> periodosAnteriores(Necesidad necesidad) {
        return List.of();
    }

    // χ3 del algoritmo semántico.
    double urgencia();

    String getTipoNombre();
}
