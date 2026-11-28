package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroEntidades;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class EspecificacionesEntidad {

    private EspecificacionesEntidad() {
    }

    static Specification<EntidadBeneficiaria> de(FiltroEntidades filtro) {
        return (entidad, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            condiciones.add(cb.isNull(entidad.get("fechaBaja")));
            if (filtro.texto() != null) {
                String patron = "%" + filtro.texto().toLowerCase(Locale.ROOT) + "%";
                condiciones.add(cb.or(
                        cb.like(cb.lower(entidad.get("razonSocial")), patron),
                        cb.like(cb.lower(entidad.get("direccion").get("localidad")), patron)));
            }
            if (filtro.tipo() != null) {
                condiciones.add(cb.equal(entidad.get("tipo"), filtro.tipo()));
            }
            if (!filtro.ids().isEmpty()) {
                condiciones.add(entidad.get("id").in(filtro.ids()));
            }
            if (filtro.sinUbicar()) {
                condiciones.add(cb.or(cb.isNull(entidad.get("latitud")), cb.isNull(entidad.get("longitud"))));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
