package ar.edu.utn.frba.ddsi.front.dto.donacion;

import ar.edu.utn.frba.ddsi.front.views.Filtros;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Los conteos que calcula donaciones-service para paneles y filtros, sin traer las
// donaciones. altasPorMes va de "yyyy-MM" a cantidad.
public record ResumenDeDonaciones(long total,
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

    public static final ResumenDeDonaciones VACIO =
            new ResumenDeDonaciones(0, Map.of(), Map.of(), Map.of(), 0, 0, 0, 0, 0, Map.of(), 0);

    public ResumenDeDonaciones {
        porEstado = porEstado == null ? Map.of() : porEstado;
        porCategoria = porCategoria == null ? Map.of() : porCategoria;
        porSubcategoria = porSubcategoria == null ? Map.of() : porSubcategoria;
        altasPorMes = altasPorMes == null ? Map.of() : altasPorMes;
    }

    public long en(String... estados) {
        long cuantas = 0;
        for (String estado : estados) {
            cuantas += porEstado.getOrDefault(estado, 0L);
        }
        return cuantas;
    }

    // Para los chips de estado: "" es el total y después cada estado, en orden.
    public Map<String, Long> porEstadoConTotal() {
        Map<String, Long> cuentas = new LinkedHashMap<>();
        cuentas.put("", total);
        Filtros.ESTADOS.forEach(e -> cuentas.put(e, porEstado.getOrDefault(e, 0L)));
        return cuentas;
    }

    public List<String> categorias() {
        return porCategoria.keySet().stream().sorted().toList();
    }
}
