package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.incentivo.InsigniaPublicaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.PerfilPublicoResponse;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record PerfilPublicoVista(
        boolean disponible,
        boolean completo,
        String nombre,
        String iniciales,
        String categoria,
        int misionesCumplidas,
        List<InsigniaPublicaResponse> insignias,
        String donaDesde,
        Integer donaciones,
        String bienes,
        Integer mejorPuesto) {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");

    public static PerfilPublicoVista de(PerfilPublicoResponse perfil, boolean conSesion) {
        List<InsigniaPublicaResponse> insignias = perfil.insignias() == null ? List.of() : perfil.insignias().stream()
                .map(i -> conSesion ? i : new InsigniaPublicaResponse(i.nombre(), null, i.imagen(), null))
                .toList();
        if (!conSesion) {
            return new PerfilPublicoVista(true, false, perfil.nombre(), iniciales(perfil.nombre()), perfil.categoria(),
                    perfil.misionesCumplidas(), insignias, null, null, null, null);
        }
        long bienes = Math.round(perfil.bienes());
        return new PerfilPublicoVista(true, true, perfil.nombre(), iniciales(perfil.nombre()), perfil.categoria(),
                perfil.misionesCumplidas(), insignias,
                perfil.donaDesde() == null ? null
                        : "Dona desde " + perfil.donaDesde().format(DateTimeFormatter.ofPattern("MMMM yyyy", ES_AR)),
                perfil.donaciones(),
                NumberFormat.getIntegerInstance(ES_AR).format(bienes) + (bienes == 1 ? " bien" : " bienes"),
                perfil.mejorPuesto());
    }

    public static PerfilPublicoVista noDisponible() {
        return new PerfilPublicoVista(false, false, null, null, null, 0, List.of(), null, null, null, null);
    }

    private static String iniciales(String nombre) {
        String[] partes = nombre == null || nombre.isBlank() ? new String[]{"?"} : nombre.trim().split("\\s+");
        if (partes.length >= 2) {
            return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase(ES_AR);
        }
        return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase(ES_AR);
    }
}
