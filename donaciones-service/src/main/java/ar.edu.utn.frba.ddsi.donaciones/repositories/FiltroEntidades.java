package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;

import java.util.List;

public record FiltroEntidades(String texto, TipoEntidad tipo, List<Long> ids, boolean sinUbicar) {

    public FiltroEntidades {
        texto = texto == null || texto.isBlank() ? null : texto.trim();
        ids = ids == null ? List.of() : List.copyOf(ids);
    }

    public static FiltroEntidades ninguno() {
        return new FiltroEntidades(null, null, null, false);
    }

    public FiltroEntidades sinTipo() {
        return new FiltroEntidades(texto, null, ids, sinUbicar);
    }
}
