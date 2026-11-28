package ar.edu.utn.frba.ddsi.front.dto.donacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record DonacionResponse(
        Long donacionId,
        Long donanteId,
        String donante,
        Long subcategoriaId,
        String subcategoria,
        String categoria,
        String descripcion,
        List<BienDonadoResponse> bienes,
        LocalDate fechaDeVencimiento,
        String estadoFisico,
        String estadoDonacion,
        LocalDateTime fechaDeAlta,
        LocalDateTime fechaUltimoEstado,
        Long entidadBeneficiariaId,
        String entidadBeneficiaria) {

    public String codigo() {
        return codigoDe(donacionId);
    }

    public static String codigoDe(Long donacionId) {
        return "DON-" + donacionId;
    }

    public String estadoLegible() {
        if (estadoDonacion == null) {
            return "—";
        }
        return switch (estadoDonacion) {
            case "EN_DEPOSITO" -> "En depósito";
            case "ASIGNACION_REALIZADA" -> "Asignación realizada";
            case "LISTA_PARA_ENTREGAR" -> "Lista para entregar";
            case "EN_TRASLADO" -> "En traslado";
            case "ENTREGADA" -> "Entregada";
            case "ENTREGA_FALLIDA" -> "Entrega fallida";
            case "NO_RECIBIDA" -> "No recibida";
            case "VENCIDA" -> "Vencida";
            default -> estadoDonacion;
        };
    }

    public String claseDelChip() {
        if (estadoDonacion == null) {
            return "p-info";
        }
        return switch (estadoDonacion) {
            case "ENTREGADA" -> "p-ok";
            case "ASIGNACION_REALIZADA", "LISTA_PARA_ENTREGAR" -> "p-warn";
            case "ENTREGA_FALLIDA", "NO_RECIBIDA", "VENCIDA" -> "p-danger";
            default -> "p-info";
        };
    }

    public boolean estaEnCamino() {
        return "EN_TRASLADO".equals(estadoDonacion);
    }

    public boolean fueEntregada() {
        return "ENTREGADA".equals(estadoDonacion);
    }

    private static final Map<String, String> PROXIMO_PASO_DE_LA_ENTIDAD = Map.of(
            "ASIGNACION_REALIZADA", "El depósito la va a cargar en la ruta de un camión.",
            "LISTA_PARA_ENTREGAR", "Sale del depósito en la próxima ruta.",
            "EN_TRASLADO", "Cuando llegue, confirmá la recepción de la entrega desde Seguimiento.",
            "ENTREGA_FALLIDA", "Administración está revisando qué pasó con la entrega.");

    public String proximoPasoParaLaEntidad() {
        return estadoDonacion == null ? null : PROXIMO_PASO_DE_LA_ENTIDAD.get(estadoDonacion);
    }

    public boolean esperaRecepcion() {
        return "LISTA_PARA_ENTREGAR".equals(estadoDonacion) || "EN_TRASLADO".equals(estadoDonacion);
    }

    public boolean venceEstaSemana() {
        return fechaDeVencimiento != null
                && !fechaDeVencimiento.isBefore(LocalDate.now())
                && fechaDeVencimiento.isBefore(LocalDate.now().plusDays(7));
    }

    public boolean estaVencida() {
        return fechaDeVencimiento != null && fechaDeVencimiento.isBefore(LocalDate.now());
    }

    public boolean estaAsignada() {
        return entidadBeneficiariaId != null;
    }

    public String bienDonado() {
        if (descripcion != null && !descripcion.isBlank()) {
            return descripcion;
        }
        if (bienes == null || bienes.isEmpty()) {
            return subcategoria != null ? subcategoria : "—";
        }
        return bienes.stream().map(BienDonadoResponse::resumen).reduce((a, b) -> a + ", " + b).orElse("—");
    }

    // La primera foto que tenga alguno de sus bienes (la cargada al recibirla en el depósito).
    public String foto() {
        if (bienes == null) {
            return null;
        }
        return bienes.stream().map(BienDonadoResponse::foto).filter(f -> f != null && !f.isBlank()).findFirst().orElse(null);
    }

    public double cantidadTotal() {
        if (bienes == null) {
            return 0;
        }
        return bienes.stream().mapToDouble(b -> b.cantidad() == null ? 0 : b.cantidad()).sum();
    }

    public String unidad() {
        if (bienes == null || bienes.isEmpty() || bienes.getFirst().unidad() == null) {
            return "unidades";
        }
        return bienes.getFirst().unidad().toLowerCase();
    }

    public String cantidadConUnidad() {
        return java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("es-AR")).format(this.cantidadTotal())
                + " " + this.unidad();
    }

    public String categoriaYSubcategoria() {
        if (categoria == null) {
            return subcategoria == null ? "—" : subcategoria;
        }
        return categoria + " · " + subcategoria;
    }

    public int pasoDelRecorrido() {
        if (estadoDonacion == null) {
            return 0;
        }
        return switch (estadoDonacion) {
            case "EN_DEPOSITO" -> 1;
            case "ASIGNACION_REALIZADA" -> 2;
            case "LISTA_PARA_ENTREGAR" -> 3;
            case "EN_TRASLADO" -> 4;
            case "ENTREGADA" -> 5;
            default -> 0;
        };
    }
}
