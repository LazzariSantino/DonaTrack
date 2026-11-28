package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// foto: la que subió la entidad al recibir la entrega (null si no subió ninguna).
public record PinDelMapa(DonacionResponse donacion, EntidadResponse entidad, String foto) {
    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter FECHA_LARGA = DateTimeFormatter.ofPattern("d 'de' MMMM, yyyy", ES_AR);
    private static final List<String> FONDOS = List.of("bg-sky", "bg-gold", "bg-teal", "bg-coral");

    public static Map<EntidadResponse, List<PinDelMapa>> porEntidad(List<DonacionResponse> donaciones,
                                                                    List<EntidadResponse> entidades,
                                                                    Map<Long, String> fotos) {
        Map<Long, EntidadResponse> porId = new HashMap<>();
        entidades.forEach(e -> porId.put(e.id(), e));
        Map<EntidadResponse, List<PinDelMapa>> grupos = new LinkedHashMap<>();
        for (DonacionResponse donacion : donaciones) {
            EntidadResponse entidad = porId.get(donacion.entidadBeneficiariaId());
            if (entidad != null && entidad.tieneCoordenadas()) {
                grupos.computeIfAbsent(entidad, e -> new ArrayList<>()).add(new PinDelMapa(donacion, entidad, fotos.get(donacion.donacionId())));
            }
        }
        return grupos;
    }

    public static String idDelPunto(EntidadResponse entidad) {
        return "entidad-" + entidad.id();
    }

    public String fecha() {
        return donacion.fechaUltimoEstado() == null ? "—" : FECHA_LARGA.format(donacion.fechaUltimoEstado());
    }

    public String barrio() {
        return entidad.localidad() == null ? "—" : entidad.localidad();
    }

    public String cantidad() {
        NumberFormat formato = NumberFormat.getNumberInstance(ES_AR);
        formato.setMaximumFractionDigits(1);
        return formato.format(donacion.cantidadTotal()) + " " + donacion.unidad().toLowerCase(ES_AR);
    }

    public String claseDeFondo() {
        return FONDOS.get((int) (Math.abs(donacion.donacionId()) % FONDOS.size()));
    }
}
