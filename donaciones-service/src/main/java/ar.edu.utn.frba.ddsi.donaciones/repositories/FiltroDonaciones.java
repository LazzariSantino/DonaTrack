package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;

import java.time.LocalDate;
import java.util.List;

// Criterios con los que se listan las donaciones. Todos son opcionales: el que viene en
// null (o vacío) no filtra. donanteId y entidadId acotan el listado a las donaciones de
// un donante o a las asignadas a una entidad.
public record FiltroDonaciones(List<EstadoDonacion> estados,
                               List<String> categorias,
                               List<String> subcategorias,
                               Boolean asignada,
                               List<Long> ids,
                               String texto,
                               Long donanteId,
                               Long entidadId,
                               LocalDate altaDesde,
                               LocalDate altaHasta) {

    public FiltroDonaciones {
        estados = estados == null ? List.of() : List.copyOf(estados);
        categorias = categorias == null ? List.of() : List.copyOf(categorias);
        subcategorias = subcategorias == null ? List.of() : List.copyOf(subcategorias);
        ids = ids == null ? List.of() : List.copyOf(ids);
        texto = texto == null || texto.isBlank() ? null : texto.trim();
        if (altaDesde != null && altaHasta != null && altaDesde.isAfter(altaHasta)) {
            throw new IllegalArgumentException("altaDesde no puede ser posterior a altaHasta");
        }
    }

    public static FiltroDonaciones ninguno() {
        return new FiltroDonaciones(null, null, null, null, null, null, null, null, null, null);
    }

    public FiltroDonaciones delDonante(Long id) {
        return new FiltroDonaciones(estados, categorias, subcategorias, asignada, ids, texto, id, entidadId, altaDesde, altaHasta);
    }

    public FiltroDonaciones deLaEntidad(Long id) {
        return new FiltroDonaciones(estados, categorias, subcategorias, asignada, ids, texto, donanteId, id, altaDesde, altaHasta);
    }
}
