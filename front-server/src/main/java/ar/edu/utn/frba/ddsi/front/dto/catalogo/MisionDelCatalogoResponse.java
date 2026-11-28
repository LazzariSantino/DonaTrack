package ar.edu.utn.frba.ddsi.front.dto.catalogo;

public record MisionDelCatalogoResponse(
        Long id,
        String nombre,
        String descripcion,
        int objetivo,
        String estrategia,
        boolean activa,
        Long insigniaId,
        String insignia,
        String imagenInsignia) {

    public TipoDeMision tipo() {
        return TipoDeMision.de(estrategia);
    }

    public String objetivoEnPalabras() {
        TipoDeMision tipo = this.tipo();
        return tipo == null ? String.valueOf(objetivo) : objetivo + " " + tipo.getUnidad();
    }
}
