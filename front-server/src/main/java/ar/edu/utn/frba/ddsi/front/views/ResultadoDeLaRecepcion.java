package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

// El aviso que ve el admin al confirmar una recepción: en cuántas donaciones se dividió el
// lote y con qué criterio (subcategoría, estado o vencimiento).
public final class ResultadoDeLaRecepcion {
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ResultadoDeLaRecepcion() {
    }

    public static String aviso(List<DonacionResponse> donaciones) {
        String detalle = donaciones.stream().map(ResultadoDeLaRecepcion::renglon).collect(Collectors.joining("; "));
        return (donaciones.size() == 1
                ? "Quedó 1 donación en depósito: "
                : "El lote se dividió en " + donaciones.size() + " donaciones en depósito: ") + detalle + ".";
    }

    private static String renglon(DonacionResponse donacion) {
        String criterio = donacion.fechaDeVencimiento() != null
                ? "vence el " + donacion.fechaDeVencimiento().format(DIA)
                : donacion.estadoFisico() == null ? null : donacion.estadoFisico().toLowerCase();
        return donacion.subcategoria() + (criterio == null ? "" : ", " + criterio)
                + " (" + donacion.cantidadConUnidad() + ")";
    }
}
