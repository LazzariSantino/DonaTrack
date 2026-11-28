package ar.edu.utn.frba.ddsi.donaciones.models.entities.segmentador;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class Segmentador {
    private static final int LARGO_MAXIMO = 255;   // el de la columna donacion.descripcion

    public List<Donacion> segmentar(CargaDonacion carga) {
        Map<ClaveSegmentacion, List<BienDonado>> bienesAgrupados = carga.getBienes().stream()
                .collect(Collectors.groupingBy(this::generarClave));

        return bienesAgrupados.entrySet().stream()
                .map(entry -> {
                    ClaveSegmentacion clave = entry.getKey();
                    List<BienDonado> bienesDelGrupo = entry.getValue();

                    return new Donacion(
                            carga.getDonante(),
                            descripcionDe(bienesDelGrupo),
                            clave.subcategoria(),
                            bienesDelGrupo,
                            clave.fechaVencimiento(),
                            clave.estado()
                    );
                })
                .toList();
    }

    // La donación se describe con lo que trae ("Sillas de madera, Sillas plásticas"): es lo
    // que el algoritmo semántico compara con la descripción de cada necesidad.
    private static String descripcionDe(List<BienDonado> bienes) {
        String descripcion = bienes.stream()
                .map(bien -> bien.getBien().getDescripcion())
                .distinct()
                .collect(Collectors.joining(", "));
        return descripcion.length() <= LARGO_MAXIMO ? descripcion : descripcion.substring(0, LARGO_MAXIMO - 1) + "…";
    }

    public ClaveSegmentacion generarClave(BienDonado bienDonado) {
        return new ClaveSegmentacion(
                bienDonado.getBien().getSubcategoria(),
                bienDonado.getFechaVencimiento(),
                bienDonado.getEstadoFisico()
        );
    }
}