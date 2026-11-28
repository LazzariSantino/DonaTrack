package ar.edu.utn.frba.ddsi.front.dto.catalogo;

import java.util.List;

public record CategoriaDelCatalogoResponse(
        Long id,
        String nombre,
        int orden,
        List<MisionDelCatalogoResponse> misiones) {

    public long activas() {
        return misiones == null ? 0 : misiones.stream().filter(MisionDelCatalogoResponse::activa).count();
    }
}
