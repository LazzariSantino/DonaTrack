package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.repositories.ResumenDonaciones;

import java.util.Map;

public record ResumenDonacionesResponse(long total,
                                        Map<String, Long> porEstado,
                                        Map<String, Long> porCategoria,
                                        Map<String, Long> porSubcategoria,
                                        long sinAsignar,
                                        long entidadesAlcanzadas,
                                        long porVencer,
                                        long vencidas,
                                        double cantidadDeBienes,
                                        Map<String, Long> altasPorMes,
                                        long cargas) {

    public static ResumenDonacionesResponse de(ResumenDonaciones resumen) {
        return new ResumenDonacionesResponse(resumen.total(), resumen.porEstado(), resumen.porCategoria(),
                resumen.porSubcategoria(), resumen.sinAsignar(), resumen.entidadesAlcanzadas(),
                resumen.porVencer(), resumen.vencidas(), resumen.cantidadDeBienes(), resumen.altasPorMes(),
                resumen.cargas());
    }
}
