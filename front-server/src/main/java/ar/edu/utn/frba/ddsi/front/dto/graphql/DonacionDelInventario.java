package ar.edu.utn.frba.ddsi.front.dto.graphql;

import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Una fila del inventario del admin, con sólo los campos que pide la consulta GraphQL.
// Se pasa a DonacionResponse para reusar la vista; lo que no se pidió queda en null.
public record DonacionDelInventario(Long id, String descripcion, String estado, String estadoFisico,
                                    LocalDate fechaVencimiento, LocalDateTime fechaDeAlta, Nombre categoria,
                                    Nombre subcategoria, List<Bien> bienes, Donante donante,
                                    Entidad entidadBeneficiaria) {

    public static final String CONSULTA = """
            query Inventario($filtro: FiltroDonaciones, $pagina: Int, $tamanio: Int) {
              donaciones(filtro: $filtro, pagina: $pagina, tamanio: $tamanio) {
                pagina tamanio totalElementos totalPaginas primera ultima
                contenido {
                  id descripcion estado estadoFisico fechaVencimiento fechaDeAlta
                  categoria { nombre }
                  subcategoria { nombre }
                  bienes { descripcion cantidad unidad foto }
                  donante { id nombre }
                  entidadBeneficiaria { id razonSocial }
                }
              }
            }""";

    public record Nombre(String nombre) {
    }

    public record Donante(Long id, String nombre) {
    }

    public record Entidad(Long id, String razonSocial) {
    }

    public record Bien(String descripcion, Double cantidad, String unidad, String foto) {
    }

    public DonacionResponse comoRespuesta() {
        List<BienDonadoResponse> bienesDeLaVista = bienes == null ? List.of() : bienes.stream()
                .map(b -> new BienDonadoResponse(b.cantidad(), b.unidad(), b.descripcion(), b.foto()))
                .toList();
        return new DonacionResponse(id, donante == null ? null : donante.id(), donante == null ? null : donante.nombre(),
                null, nombreDe(subcategoria), nombreDe(categoria), descripcion, bienesDeLaVista, fechaVencimiento,
                estadoFisico, estado, fechaDeAlta, null,
                entidadBeneficiaria == null ? null : entidadBeneficiaria.id(),
                entidadBeneficiaria == null ? null : entidadBeneficiaria.razonSocial());
    }

    private static String nombreDe(Nombre nombre) {
        return nombre == null ? null : nombre.nombre();
    }
}
