package ar.edu.utn.frba.ddsi.donaciones.repositories;

import java.util.Map;

// Conteos de un conjunto de donaciones (todas, las de un donante o las asignadas a una
// entidad), calculados por la base para los paneles y los filtros del front.
// altasPorMes va de "yyyy-MM" a cantidad, para los últimos seis meses.
public record ResumenDonaciones(long total,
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
}
