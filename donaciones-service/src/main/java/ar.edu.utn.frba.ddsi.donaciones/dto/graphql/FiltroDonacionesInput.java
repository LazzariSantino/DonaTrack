package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroDonaciones;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// El input FiltroDonaciones del esquema GraphQL.
public record FiltroDonacionesInput(EstadoDonacion estado,
                                    List<EstadoDonacion> estados,
                                    List<String> categorias,
                                    List<String> subcategorias,
                                    Boolean asignada,
                                    List<Long> ids,
                                    String texto,
                                    Long donanteId,
                                    Long entidadId,
                                    String altaDesde,
                                    String altaHasta) {

    public static FiltroDonaciones aFiltro(FiltroDonacionesInput input) {
        if (input == null) {
            return FiltroDonaciones.ninguno();
        }
        Set<EstadoDonacion> buscados = new LinkedHashSet<>();
        if (input.estado != null) {
            buscados.add(input.estado);
        }
        if (input.estados != null) {
            buscados.addAll(input.estados);
        }
        return new FiltroDonaciones(List.copyOf(buscados), input.categorias, input.subcategorias, input.asignada,
                input.ids, input.texto, input.donanteId, input.entidadId,
                fecha(input.altaDesde, "altaDesde"), fecha(input.altaHasta, "altaHasta"));
    }

    private static LocalDate fecha(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(campo + " tiene que ser una fecha como 2026-11-20");
        }
    }
}
