package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoNecesidad;

import java.util.List;

// Criterios con los que se listan las necesidades. Todos son opcionales: el que viene en
// null (o vacío) no filtra. Se resuelven en SQL; el estado no está acá porque depende del
// período vigente y no es una columna.
public record FiltroNecesidades(Long entidadId,
                                TipoNecesidad tipo,
                                List<String> subcategorias,
                                List<Long> ids,
                                String texto,
                                Vigencia vigencia) {

    // ACTIVAS: las que no se cerraron (como siempre). VIGENTES: además, sin las extraordinarias
    // ya cubiertas. PASADAS: las cerradas y las extraordinarias cubiertas.
    public enum Vigencia { ACTIVAS, VIGENTES, PASADAS }

    public FiltroNecesidades {
        subcategorias = subcategorias == null ? List.of() : List.copyOf(subcategorias);
        ids = ids == null ? List.of() : List.copyOf(ids);
        texto = texto == null || texto.isBlank() ? null : texto.trim();
        vigencia = vigencia == null ? Vigencia.ACTIVAS : vigencia;
    }

    public FiltroNecesidades(Long entidadId, TipoNecesidad tipo, List<String> subcategorias, List<Long> ids) {
        this(entidadId, tipo, subcategorias, ids, null, null);
    }

    public static FiltroNecesidades ninguno() {
        return new FiltroNecesidades(null, null, null, null);
    }

    public FiltroNecesidades deLaEntidad(Long id) {
        return new FiltroNecesidades(id, tipo, subcategorias, ids, texto, vigencia);
    }

    public FiltroNecesidades conTexto(String buscado) {
        return new FiltroNecesidades(entidadId, tipo, subcategorias, ids, buscado, vigencia);
    }

    public FiltroNecesidades en(Vigencia buscada) {
        return new FiltroNecesidades(entidadId, tipo, subcategorias, ids, texto, buscada);
    }

    public boolean incluyeCerradas() {
        return vigencia == Vigencia.PASADAS;
    }

    public boolean seFiltraEnMemoria() {
        return vigencia != Vigencia.ACTIVAS;
    }
}
