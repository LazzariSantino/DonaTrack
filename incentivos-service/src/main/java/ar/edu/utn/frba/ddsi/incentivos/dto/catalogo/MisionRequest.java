package ar.edu.utn.frba.ddsi.incentivos.dto.catalogo;

public record MisionRequest(
        String nombre,
        String descripcion,
        Integer objetivo,
        String estrategia,
        Long insigniaId,
        Integer posicion) {

    public MisionRequest(String nombre, String descripcion, Integer objetivo, String estrategia, Long insigniaId) {
        this(nombre, descripcion, objetivo, estrategia, insigniaId, null);
    }
}
