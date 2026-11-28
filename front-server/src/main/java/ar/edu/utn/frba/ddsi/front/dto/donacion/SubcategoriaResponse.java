package ar.edu.utn.frba.ddsi.front.dto.donacion;

public record SubcategoriaResponse(Long id, String nombre, Long categoriaId, String categoriaNombre, String condicion) {

    public boolean pideEstadoFisico() {
        return "DURABLE".equals(condicion);
    }

    public boolean pideVencimiento() {
        return "PERECEDERO".equals(condicion);
    }
}
