package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donante.BusquedaDeDonantes;

import java.util.List;

public record DonantesEncontrados(List<DonanteEncontrado> donantes, long coincidencias) {

    public static final DonantesEncontrados NINGUNO = new DonantesEncontrados(List.of(), 0);

    public static DonantesEncontrados de(BusquedaDeDonantes busqueda) {
        return new DonantesEncontrados(busqueda.donantes().stream().map(DonanteEncontrado::de).toList(),
                busqueda.coincidencias());
    }
}
