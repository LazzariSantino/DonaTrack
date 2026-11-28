package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.HistorialEstadoResponse;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public record HistorialDeDonacion(List<HistorialEstadoResponse> pasos) {

    public static Map<Long, HistorialDeDonacion> de(List<DonacionResponse> donaciones,
                                                    Function<Long, List<HistorialEstadoResponse>> buscar) {
        Map<Long, HistorialDeDonacion> historiales = new HashMap<>();
        for (DonacionResponse donacion : donaciones) {
            List<HistorialEstadoResponse> pasos;
            try {
                pasos = buscar.apply(donacion.donacionId());
            } catch (RuntimeException e) {
                pasos = List.of();
            }
            historiales.put(donacion.donacionId(), new HistorialDeDonacion(pasos == null ? List.of() : pasos));
        }
        return historiales;
    }

    public boolean estaVacio() {
        return pasos.isEmpty();
    }

    public String fechaDeAsignacion() {
        return pasos.stream()
                .filter(paso -> "ASIGNACION_REALIZADA".equals(paso.estado()) && paso.fecha() != null)
                .reduce((primera, segunda) -> segunda)
                .map(paso -> paso.fecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                .orElse("—");
    }
}
