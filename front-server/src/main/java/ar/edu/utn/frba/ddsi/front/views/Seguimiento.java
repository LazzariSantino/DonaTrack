package ar.edu.utn.frba.ddsi.front.views;

import java.util.ArrayList;
import java.util.List;

public record Seguimiento(List<Long> elegidas) {

    public boolean sigue(Long donacionId) {
        return elegidas.contains(donacionId);
    }

    public List<Long> alternar(Long donacionId) {
        List<Long> nuevas = new ArrayList<>(elegidas);
        if (!nuevas.remove(donacionId)) {
            nuevas.add(donacionId);
        }
        return nuevas;
    }
}
