package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroNecesidades;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

// Traduce un FiltroNecesidades a condiciones SQL, para que el filtrado y la paginación los
// resuelva la base y no la memoria del servicio o del front.
final class EspecificacionesNecesidad {

    private EspecificacionesNecesidad() {
    }

    static Specification<Necesidad> de(FiltroNecesidades filtro) {
        return (necesidad, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (!filtro.incluyeCerradas()) {
                condiciones.add(cb.isNull(necesidad.get("fechaBaja")));
            }
            if (filtro.texto() != null) {
                String patron = "%" + filtro.texto().toLowerCase() + "%";
                condiciones.add(cb.or(
                        cb.like(cb.lower(necesidad.get("descripcion")), patron),
                        cb.like(cb.lower(necesidad.get("motivo")), patron),
                        cb.like(cb.lower(necesidad.get("subcategoria").get("nombre")), patron)));
            }
            if (filtro.entidadId() != null) {
                condiciones.add(cb.equal(necesidad.get("entidadNecesitada").get("id"), filtro.entidadId()));
            }
            if (filtro.tipo() != null) {
                // El converter de la columna 'tipo' traduce el objeto a su nombre en la consulta.
                condiciones.add(cb.equal(necesidad.get("tipo"), filtro.tipo()));
            }
            if (!filtro.subcategorias().isEmpty()) {
                condiciones.add(necesidad.get("subcategoria").get("nombre").in(filtro.subcategorias()));
            }
            if (!filtro.ids().isEmpty()) {
                condiciones.add(necesidad.get("id").in(filtro.ids()));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
