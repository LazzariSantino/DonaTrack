package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donante.DonanteResponse;

public record DonanteEncontrado(Long id, String nombre, String identificacion, String iniciales) {

    public static DonanteEncontrado de(DonanteResponse donante) {
        return new DonanteEncontrado(donante.id(), donante.nombreVisible(),
                donante.detalle() == null ? "" : donante.detalle().identificacion(), donante.iniciales());
    }
}
