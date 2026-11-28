package ar.edu.utn.frba.ddsi.donaciones.events;

public record DonanteRegistradoEvent(
        Long idDonante,
        String nombre) {
}
