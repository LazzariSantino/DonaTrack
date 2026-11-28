package ar.edu.utn.frba.ddsi.incentivos.dto.catalogo;

import java.util.List;

public record CategoriaDelCatalogoResponse(
        Long id,
        String nombre,
        int orden,
        List<MisionDelCatalogoResponse> misiones) {
}
