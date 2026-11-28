package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Asignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.RegistroEstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaJuridica;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroDonaciones;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Traduce un FiltroDonaciones a condiciones SQL, para que el filtrado y la paginación los
// resuelva la base y no la memoria del servicio o del front.
final class EspecificacionesDonacion {

    private EspecificacionesDonacion() {
    }

    static Specification<Donacion> de(FiltroDonaciones filtro) {
        return (donacion, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (!filtro.estados().isEmpty()) {
                condiciones.add(estaEn(donacion, consulta.subquery(Long.class), cb, filtro.estados()));
            }
            if (!filtro.categorias().isEmpty()) {
                condiciones.add(donacion.get("subcategoria").get("categoria").get("nombre").in(filtro.categorias()));
            }
            if (!filtro.subcategorias().isEmpty()) {
                condiciones.add(donacion.get("subcategoria").get("nombre").in(filtro.subcategorias()));
            }
            if (!filtro.ids().isEmpty()) {
                condiciones.add(donacion.get("id").in(filtro.ids()));
            }
            if (filtro.donanteId() != null) {
                condiciones.add(cb.equal(donacion.get("donante").get("id"), filtro.donanteId()));
            }
            if (filtro.entidadId() != null) {
                condiciones.add(donacion.get("id").in(asignadas(consulta.subquery(Long.class), cb, filtro.entidadId())));
            }
            if (filtro.asignada() != null) {
                Predicate asignada = donacion.get("id").in(asignadas(consulta.subquery(Long.class), cb, null));
                condiciones.add(filtro.asignada() ? asignada : cb.not(asignada));
            }
            if (filtro.altaDesde() != null || filtro.altaHasta() != null) {
                condiciones.addAll(dadaDeAltaEntre(donacion, consulta.subquery(LocalDateTime.class), cb,
                        filtro.altaDesde(), filtro.altaHasta()));
            }
            if (filtro.texto() != null) {
                condiciones.add(coincideConElTexto(donacion, consulta, cb, filtro.texto()));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    // La donación no guarda su estado: es el del último registro del historial. Se compara
    // por id y no por fecha porque dos transiciones pueden caer en el mismo instante.
    private static Predicate estaEn(Root<Donacion> donacion, Subquery<Long> ultimo, CriteriaBuilder cb,
                                    List<EstadoDonacion> estados) {
        Root<Donacion> otra = ultimo.from(Donacion.class);
        Join<Donacion, RegistroEstadoDonacion> registros = otra.join("historialEstados");
        ultimo.select(cb.max(registros.get("id"))).where(cb.equal(otra.get("id"), donacion.get("id")));

        Join<Donacion, RegistroEstadoDonacion> registro = donacion.join("historialEstados");
        return cb.and(registro.get("estado").in(estados), cb.equal(registro.get("id"), ultimo));
    }

    private static List<Predicate> dadaDeAltaEntre(Root<Donacion> donacion, Subquery<LocalDateTime> alta,
                                                   CriteriaBuilder cb, LocalDate desde, LocalDate hasta) {
        Root<Donacion> otra = alta.from(Donacion.class);
        Join<Donacion, RegistroEstadoDonacion> registros = otra.join("historialEstados");
        alta.select(cb.least(registros.<LocalDateTime>get("fecha"))).where(cb.equal(otra.get("id"), donacion.get("id")));

        List<Predicate> condiciones = new ArrayList<>();
        if (desde != null) {
            condiciones.add(cb.greaterThanOrEqualTo(alta, desde.atStartOfDay()));
        }
        if (hasta != null) {
            condiciones.add(cb.lessThan(alta, hasta.plusDays(1).atStartOfDay()));
        }
        return condiciones;
    }

    private static Subquery<Long> asignadas(Subquery<Long> subconsulta, CriteriaBuilder cb, Long entidadId) {
        Root<Necesidad> necesidad = subconsulta.from(Necesidad.class);
        Join<Necesidad, Asignacion> asignacion = necesidad.join("asignaciones");
        subconsulta.select(asignacion.get("donacion").get("id"));
        if (entidadId != null) {
            subconsulta.where(cb.equal(necesidad.get("entidadNecesitada").get("id"), entidadId));
        }
        return subconsulta;
    }

    // Busca por código (DON-12 o 12) o por el nombre del donante.
    private static Predicate coincideConElTexto(Root<Donacion> donacion,
                                                jakarta.persistence.criteria.CriteriaQuery<?> consulta,
                                                CriteriaBuilder cb, String texto) {
        String buscado = "%" + texto.toLowerCase(Locale.ROOT) + "%";

        Subquery<Long> humanas = consulta.subquery(Long.class);
        Root<PersonaHumana> humana = humanas.from(PersonaHumana.class);
        humanas.select(humana.get("id")).where(cb.like(cb.lower(
                cb.concat(cb.concat(humana.<String>get("nombre"), " "),
                        cb.coalesce(humana.<String>get("apellido"), ""))), buscado));

        Subquery<Long> juridicas = consulta.subquery(Long.class);
        Root<PersonaJuridica> juridica = juridicas.from(PersonaJuridica.class);
        juridicas.select(juridica.get("id")).where(cb.like(cb.lower(juridica.<String>get("razonSocial")), buscado));

        List<Predicate> alternativas = new ArrayList<>(List.of(
                donacion.get("donante").get("id").in(humanas),
                donacion.get("donante").get("id").in(juridicas)));
        Long codigo = codigoDe(texto);
        if (codigo != null) {
            alternativas.add(cb.equal(donacion.get("id"), codigo));
        }
        return cb.or(alternativas.toArray(Predicate[]::new));
    }

    private static Long codigoDe(String texto) {
        String numero = texto.toUpperCase(Locale.ROOT).replaceFirst("^DON-", "");
        try {
            return Long.parseLong(numero);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
