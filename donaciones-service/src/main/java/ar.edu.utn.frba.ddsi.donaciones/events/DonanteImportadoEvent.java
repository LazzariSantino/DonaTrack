package ar.edu.utn.frba.ddsi.donaciones.events;

public record DonanteImportadoEvent(
        Long idDonante,
        String nombre,
        String medioContacto,
        String valorContacto,
        String invitacion) {
}
