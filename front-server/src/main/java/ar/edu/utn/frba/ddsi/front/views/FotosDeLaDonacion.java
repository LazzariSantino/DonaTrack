package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.FotoEntregaResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public record FotosDeLaDonacion(List<String> delBien, List<String> deLaRecepcion, boolean recepcionNoDisponible) {

    public static Map<Long, FotosDeLaDonacion> de(List<DonacionResponse> donaciones,
                                                  Function<Long, EntregaResponse> entregaDe) {
        Map<Long, FotosDeLaDonacion> fotos = new HashMap<>();
        for (DonacionResponse donacion : donaciones) {
            List<String> delBien = donacion.bienes() == null ? List.of() : donacion.bienes().stream()
                    .map(BienDonadoResponse::foto)
                    .filter(foto -> foto != null && !foto.isBlank())
                    .toList();
            List<String> deLaRecepcion = List.of();
            boolean noDisponible = false;
            if (donacion.fueEntregada()) {
                try {
                    deLaRecepcion = fotosDe(entregaDe.apply(donacion.donacionId()));
                } catch (RuntimeException e) {
                    noDisponible = true;
                }
            }
            fotos.put(donacion.donacionId(), new FotosDeLaDonacion(delBien, deLaRecepcion, noDisponible));
        }
        return fotos;
    }

    private static List<String> fotosDe(EntregaResponse entrega) {
        if (entrega == null || !entrega.fueEntregada() || entrega.fotos() == null) {
            return List.of();
        }
        return entrega.fotos().stream()
                .map(FotoEntregaResponse::url)
                .filter(Objects::nonNull)
                .toList();
    }

    public boolean hayAlguna() {
        return !delBien.isEmpty() || !deLaRecepcion.isEmpty() || recepcionNoDisponible;
    }
}
